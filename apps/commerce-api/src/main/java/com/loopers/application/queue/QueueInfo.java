package com.loopers.application.queue;

import com.loopers.domain.queue.QueueSnapshot;

/**
 * Queue 응용 레이어 응답.
 * <ul>
 *   <li>{@code state} = WAITING / ADMITTED / NOT_IN_QUEUE</li>
 *   <li>{@code rank} = 0-indexed 순번 (null 이면 큐에 없음)</li>
 *   <li>{@code estimatedWaitSeconds} = 앞 사람 수 / 초당 처리량 기준 예상 대기 시간</li>
 *   <li>{@code token} = 발급된 입장 토큰 (ADMITTED 일 때만 non-null)</li>
 * </ul>
 */
public record QueueInfo(
    Long userId,
    QueueSnapshot.State state,
    Integer rank,
    long totalWaiting,
    Long estimatedWaitSeconds,
    String token
) {

    static QueueInfo from(QueueSnapshot snapshot, Long estimatedWaitSeconds) {
        return new QueueInfo(
            snapshot.userId(),
            snapshot.state(),
            snapshot.rank(),
            snapshot.totalWaiting(),
            estimatedWaitSeconds,
            snapshot.token()
        );
    }
}
