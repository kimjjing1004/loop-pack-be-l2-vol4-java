package com.loopers.interfaces.api.queue;

import com.loopers.application.queue.QueueInfo;
import com.loopers.domain.queue.QueueSnapshot;

public final class QueueV1Dto {

    private QueueV1Dto() {}

    public record QueueResponse(
        Long userId,
        QueueSnapshot.State state,
        Integer rank,
        long totalWaiting,
        Long estimatedWaitSeconds,
        String token
    ) {
        public static QueueResponse from(QueueInfo info) {
            return new QueueResponse(
                info.userId(),
                info.state(),
                info.rank(),
                info.totalWaiting(),
                info.estimatedWaitSeconds(),
                info.token()
            );
        }
    }

    public record TotalWaitingResponse(long totalWaiting) {}
}
