package com.loopers.domain.queue;

import com.loopers.support.error.CoreException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueueServiceTest {

    private static final Duration TTL = Duration.ofMinutes(5);

    private FakeWaitingQueue queue;
    private FakeEntryTokenStore tokens;
    private QueueService service;

    @BeforeEach
    void setUp() {
        queue = new FakeWaitingQueue();
        tokens = new FakeEntryTokenStore();
        service = new QueueService(queue, tokens);
    }

    @DisplayName("진입")
    @Nested
    class Enter {

        @DisplayName("첫 진입은 성공하고 순번 0 을 받는다.")
        @Test
        void firstEnter() {
            boolean entered = service.enter(100L, 1L);

            assertThat(entered).isTrue();
            assertThat(service.snapshot(100L).rank()).isZero();
        }

        @DisplayName("같은 사용자의 두 번째 진입은 스킵되고 순번이 유지된다.")
        @Test
        void duplicateEnterKeepsRank() {
            service.enter(100L, 1L);
            service.enter(200L, 2L);

            boolean second = service.enter(100L, 999L); // score 를 뒤로 밀어도 무시

            assertThat(second).isFalse();
            assertThat(service.snapshot(100L).rank()).isZero();
            assertThat(service.snapshot(200L).rank()).isEqualTo(1);
        }

        @DisplayName("이미 토큰을 보유한 사용자는 대기열에 들어가지 않는다.")
        @Test
        void skipWhenAlreadyHoldingToken() {
            service.enter(100L, 1L);
            service.admit(1, TTL);

            boolean reEnter = service.enter(100L, 2L);

            assertThat(reEnter).isFalse();
            assertThat(service.snapshot(100L).state()).isEqualTo(QueueSnapshot.State.ADMITTED);
        }

        @DisplayName("잘못된 userId 는 BAD_REQUEST.")
        @Test
        void invalidUserIdRejected() {
            assertThatThrownBy(() -> service.enter(null, 1L)).isInstanceOf(CoreException.class);
            assertThatThrownBy(() -> service.enter(0L, 1L)).isInstanceOf(CoreException.class);
        }
    }

    @DisplayName("스케줄러 입장 처리(admit)")
    @Nested
    class Admit {

        @DisplayName("배치 크기만큼 앞에서 pop 하고 각자에게 토큰을 발급한다.")
        @Test
        void popsAndIssues() {
            service.enter(100L, 1L);
            service.enter(200L, 2L);
            service.enter(300L, 3L);

            int issued = service.admit(2, TTL);

            assertThat(issued).isEqualTo(2);
            assertThat(service.snapshot(100L).state()).isEqualTo(QueueSnapshot.State.ADMITTED);
            assertThat(service.snapshot(200L).state()).isEqualTo(QueueSnapshot.State.ADMITTED);
            assertThat(service.snapshot(300L).rank()).isZero(); // 남은 사람이 앞으로
        }

        @DisplayName("대기열이 비어있으면 발급 0.")
        @Test
        void emptyQueue() {
            assertThat(service.admit(10, TTL)).isZero();
        }

        @DisplayName("batchSize 0 이하이면 BAD_REQUEST.")
        @Test
        void invalidBatch() {
            assertThatThrownBy(() -> service.admit(0, TTL)).isInstanceOf(CoreException.class);
        }
    }

    @DisplayName("토큰 검증 & 회수")
    @Nested
    class TokenLifecycle {

        @DisplayName("발급된 토큰은 validateToken 이 true, 다른 값은 false.")
        @Test
        void validateAndRevoke() {
            service.enter(100L, 1L);
            service.admit(1, TTL);
            String token = service.snapshot(100L).token();

            assertThat(service.validateToken(100L, token)).isTrue();
            assertThat(service.validateToken(100L, "other")).isFalse();

            service.releaseToken(100L);
            assertThat(service.validateToken(100L, token)).isFalse();
            assertThat(service.snapshot(100L).state()).isEqualTo(QueueSnapshot.State.NOT_IN_QUEUE);
        }

        @DisplayName("TTL 초과 시 토큰은 무효화된다.")
        @Test
        void expiresAfterTtl() {
            service.enter(100L, 1L);
            service.admit(1, TTL);
            String token = service.snapshot(100L).token();

            tokens.advance(TTL.plusSeconds(1));

            assertThat(service.validateToken(100L, token)).isFalse();
            assertThat(service.snapshot(100L).state()).isEqualTo(QueueSnapshot.State.NOT_IN_QUEUE);
        }
    }

    @DisplayName("동시 진입 순서 보장 — score 순으로 rank 매겨진다.")
    @Test
    void concurrentEnterOrdered() {
        service.enter(300L, 3L);
        service.enter(100L, 1L);
        service.enter(200L, 2L);

        assertThat(service.snapshot(100L).rank()).isZero();
        assertThat(service.snapshot(200L).rank()).isEqualTo(1);
        assertThat(service.snapshot(300L).rank()).isEqualTo(2);
    }
}
