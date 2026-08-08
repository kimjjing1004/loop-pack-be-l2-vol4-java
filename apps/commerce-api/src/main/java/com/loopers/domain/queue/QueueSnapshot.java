package com.loopers.domain.queue;

/**
 * 현재 사용자의 대기 상태 스냅샷.
 * <ul>
 *   <li>{@code WAITING}: rank 0..N, token=null</li>
 *   <li>{@code ADMITTED}: rank=0, token=발급된 값 — 주문 API 진입 가능</li>
 *   <li>{@code NOT_IN_QUEUE}: rank=null, token=null — 진입 안내 필요</li>
 * </ul>
 */
public record QueueSnapshot(
    Long userId,
    State state,
    Integer rank,
    String token,
    long totalWaiting
) {
    public enum State { WAITING, ADMITTED, NOT_IN_QUEUE }

    public static QueueSnapshot waiting(Long userId, int rank, long totalWaiting) {
        return new QueueSnapshot(userId, State.WAITING, rank, null, totalWaiting);
    }

    public static QueueSnapshot admitted(Long userId, String token, long totalWaiting) {
        return new QueueSnapshot(userId, State.ADMITTED, 0, token, totalWaiting);
    }

    public static QueueSnapshot notInQueue(Long userId, long totalWaiting) {
        return new QueueSnapshot(userId, State.NOT_IN_QUEUE, null, null, totalWaiting);
    }
}
