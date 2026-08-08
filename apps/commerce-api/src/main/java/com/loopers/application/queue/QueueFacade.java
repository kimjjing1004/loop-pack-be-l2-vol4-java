package com.loopers.application.queue;

import com.loopers.domain.queue.QueueService;
import com.loopers.domain.queue.QueueSnapshot;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

/**
 * 대기열 유스케이스 조립.
 * <p>
 * 진입 score 는 <b>System.nanoTime + 카운터</b> 조합으로 유니크값을 확보 —
 * 같은 tick 안에 두 요청이 오더라도 tie-break 이 결정적.
 */
@RequiredArgsConstructor
@Component
public class QueueFacade {

    private final QueueService queueService;
    private final WaitTimeEstimator estimator;
    private final AtomicLong sequence = new AtomicLong();

    public QueueInfo enter(Long userId) {
        long score = nextScore();
        queueService.enter(userId, score);
        QueueSnapshot snapshot = queueService.snapshot(userId);
        return QueueInfo.from(snapshot, estimator.estimateSeconds(snapshot));
    }

    public QueueInfo position(Long userId) {
        QueueSnapshot snapshot = queueService.snapshot(userId);
        return QueueInfo.from(snapshot, estimator.estimateSeconds(snapshot));
    }

    public long totalWaiting() {
        return queueService.totalWaiting();
    }

    private long nextScore() {
        // System.nanoTime() 은 monotonic 이지만 tick 이 겹칠 수 있어 시퀀스로 tie-break
        long base = System.nanoTime() << 12;
        long tag = sequence.incrementAndGet() & 0xFFF;
        return base | tag;
    }
}
