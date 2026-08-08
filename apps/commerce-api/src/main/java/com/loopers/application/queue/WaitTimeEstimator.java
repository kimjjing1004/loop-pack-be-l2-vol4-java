package com.loopers.application.queue;

import com.loopers.domain.queue.QueueSnapshot;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 예상 대기 시간 계산.
 * <p>
 * 공식: {@code rank * (batchIntervalMs / 1000) / batchSize} → 초 단위
 * <br>즉 "앞 사람 rank 명을 처리하는 데 걸리는 배치 사이클 수 × 배치 주기".
 * <p>
 * 단순화한 모델이라 실제 부하/일시적 스파이크는 반영하지 않는다 —
 * 사용자에게는 <b>추정치</b> 임을 UI 로 명시하는 게 좋다.
 */
@Component
public class WaitTimeEstimator {

    private final long batchIntervalMs;
    private final int batchSize;

    public WaitTimeEstimator(
        @Value("${queue.admission.fixed-delay-ms:500}") long batchIntervalMs,
        @Value("${queue.admission.batch-size:12}") int batchSize
    ) {
        this.batchIntervalMs = batchIntervalMs;
        this.batchSize = Math.max(1, batchSize);
    }

    public Long estimateSeconds(QueueSnapshot snapshot) {
        if (snapshot.state() == QueueSnapshot.State.ADMITTED) return 0L;
        if (snapshot.state() == QueueSnapshot.State.NOT_IN_QUEUE) return null;
        int rank = snapshot.rank() == null ? 0 : snapshot.rank();
        // rank 0 = 다음 배치 대상 → 절반 주기 정도 안쪽
        long batchesAhead = (long) Math.ceil((rank + 1) / (double) batchSize);
        long totalMs = batchesAhead * batchIntervalMs;
        return Math.max(0L, totalMs / 1000L);
    }
}
