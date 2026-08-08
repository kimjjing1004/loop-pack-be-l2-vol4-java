package com.loopers.application.queue;

import com.loopers.domain.queue.QueueSnapshot;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WaitTimeEstimatorTest {

    // batchIntervalMs=500, batchSize=12 → 초당 24명 입장 가정
    private final WaitTimeEstimator estimator = new WaitTimeEstimator(500L, 12);

    @DisplayName("ADMITTED 는 0초.")
    @Test
    void admittedIsZero() {
        QueueSnapshot snapshot = QueueSnapshot.admitted(100L, "token", 0);

        assertThat(estimator.estimateSeconds(snapshot)).isZero();
    }

    @DisplayName("NOT_IN_QUEUE 는 null (예상 불가).")
    @Test
    void notInQueueIsNull() {
        QueueSnapshot snapshot = QueueSnapshot.notInQueue(100L, 0);

        assertThat(estimator.estimateSeconds(snapshot)).isNull();
    }

    @DisplayName("rank 0 = 다음 배치 → 배치 1주기 = 0.5초 → 0초 (반올림 하한).")
    @Test
    void rankZeroIsSubSecond() {
        QueueSnapshot snapshot = QueueSnapshot.waiting(100L, 0, 1);

        assertThat(estimator.estimateSeconds(snapshot)).isZero();
    }

    @DisplayName("rank 24 (앞에 24명) = 3배치 필요 → 1.5초 → 1초.")
    @Test
    void rank24Is1Second() {
        QueueSnapshot snapshot = QueueSnapshot.waiting(100L, 24, 25);

        assertThat(estimator.estimateSeconds(snapshot)).isEqualTo(1L);
    }

    @DisplayName("rank 1200 (앞에 1200명) = 101배치 필요 → 50.5초 → 50초.")
    @Test
    void largeRankScales() {
        QueueSnapshot snapshot = QueueSnapshot.waiting(100L, 1200, 1500);

        assertThat(estimator.estimateSeconds(snapshot)).isEqualTo(50L);
    }
}
