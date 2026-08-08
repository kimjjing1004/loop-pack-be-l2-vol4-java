package com.loopers.application.queue;

import com.loopers.domain.queue.FakeEntryTokenStore;
import com.loopers.domain.queue.FakeWaitingQueue;
import com.loopers.domain.queue.QueueService;
import com.loopers.domain.queue.QueueSnapshot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class QueueFacadeTest {

    private FakeWaitingQueue queue;
    private FakeEntryTokenStore tokens;
    private QueueService queueService;
    private QueueFacade facade;

    @BeforeEach
    void setUp() {
        queue = new FakeWaitingQueue();
        tokens = new FakeEntryTokenStore();
        queueService = new QueueService(queue, tokens);
        facade = new QueueFacade(queueService, new WaitTimeEstimator(500L, 12));
    }

    @DisplayName("enter 응답에 rank + 예상 대기 시간이 담긴다.")
    @Test
    void enterResponseIncludesRankAndEta() {
        QueueInfo info = facade.enter(100L);

        assertThat(info.state()).isEqualTo(QueueSnapshot.State.WAITING);
        assertThat(info.rank()).isZero();
        assertThat(info.estimatedWaitSeconds()).isNotNull();
        assertThat(info.token()).isNull();
    }

    @DisplayName("스케줄러가 admit 하면 다음 position 조회에서 token 이 함께 반환된다.")
    @Test
    void afterAdmitPositionIncludesToken() {
        facade.enter(100L);
        queueService.admit(1, java.time.Duration.ofMinutes(5));

        QueueInfo info = facade.position(100L);

        assertThat(info.state()).isEqualTo(QueueSnapshot.State.ADMITTED);
        assertThat(info.token()).isNotBlank();
        assertThat(info.estimatedWaitSeconds()).isZero();
    }

    @DisplayName("동시 진입 시 score 시퀀스로 tie-break 되어 순번이 결정적.")
    @Test
    void concurrentEnterIsDeterministic() {
        facade.enter(100L);
        facade.enter(200L);
        facade.enter(300L);

        assertThat(facade.position(100L).rank()).isZero();
        assertThat(facade.position(200L).rank()).isEqualTo(1);
        assertThat(facade.position(300L).rank()).isEqualTo(2);
    }

    @DisplayName("아직 대기열 미진입 사용자 position 은 NOT_IN_QUEUE, eta null.")
    @Test
    void notInQueueEtaIsNull() {
        QueueInfo info = facade.position(999L);

        assertThat(info.state()).isEqualTo(QueueSnapshot.State.NOT_IN_QUEUE);
        assertThat(info.estimatedWaitSeconds()).isNull();
    }
}
