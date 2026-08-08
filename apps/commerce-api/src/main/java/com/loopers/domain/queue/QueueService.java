package com.loopers.domain.queue;

import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.UUID;

/**
 * 대기열 도메인 서비스 — WaitingQueue 와 EntryTokenStore 두 포트의 협력을 조정.
 * <p>
 * 트랜잭션 경계 없음 — Redis 는 각 명령 단위로 원자성을 갖고,
 * 여기서 하는 조합(enter, rankOf, admit)은 <b>eventual 순번 보장</b>으로 충분.
 */
@RequiredArgsConstructor
@Component
public class QueueService {

    private final WaitingQueue waitingQueue;
    private final EntryTokenStore entryTokenStore;

    /**
     * 대기열 진입.
     * <p>이미 토큰을 보유한 사용자는 큐에 다시 넣지 않는다 — 곧바로 진입 가능한 상태.</p>
     * <p>이미 대기열에 있으면 기존 순번을 유지 (score 덮어쓰기 방지).</p>
     *
     * @param nowNanos 진입 시각 (nano-precision). 동시 진입 시 tie-break 를 위해 호출자가 유니크값 확보.
     * @return 실제로 신규 진입했으면 true, 이미 대기 중이거나 토큰 보유면 false
     */
    public boolean enter(Long userId, long nowNanos) {
        assertUserId(userId);
        if (entryTokenStore.get(userId).isPresent()) {
            return false;
        }
        return waitingQueue.enter(userId, nowNanos);
    }

    /**
     * 순번 + 토큰 (있으면) 조회 — Polling API 가 호출.
     */
    public QueueSnapshot snapshot(Long userId) {
        assertUserId(userId);
        Optional<String> token = entryTokenStore.get(userId);
        long total = waitingQueue.size();
        if (token.isPresent()) {
            return QueueSnapshot.admitted(userId, token.get(), total);
        }
        OptionalInt rank = waitingQueue.rankOf(userId);
        if (rank.isEmpty()) {
            return QueueSnapshot.notInQueue(userId, total);
        }
        return QueueSnapshot.waiting(userId, rank.getAsInt(), total);
    }

    /**
     * 스케줄러가 호출: 앞에서 batch 만큼 pop → 각자에게 토큰 발급.
     * <p>이미 토큰을 보유한 사용자에게는 재발급하지 않는다 (SET NX).</p>
     * @return 실제로 새로 토큰이 발급된 userId 수
     */
    public int admit(int batchSize, Duration ttl) {
        if (batchSize <= 0) {
            throw new CoreException(ErrorType.BAD_REQUEST, "batchSize 는 양수여야 합니다.");
        }
        List<Long> popped = waitingQueue.popNext(batchSize);
        int issued = 0;
        for (Long userId : popped) {
            String token = UUID.randomUUID().toString();
            Optional<String> result = entryTokenStore.issueIfAbsent(userId, token, ttl);
            if (result.isPresent()) issued++;
        }
        return issued;
    }

    /**
     * 토큰 검증 — 주문 API 앞 관문에서 호출.
     */
    public boolean validateToken(Long userId, String token) {
        if (userId == null || token == null || token.isBlank()) return false;
        return entryTokenStore.isValid(userId, token);
    }

    /**
     * 토큰 회수 — 주문 완료 후 호출.
     */
    public void releaseToken(Long userId) {
        assertUserId(userId);
        entryTokenStore.revoke(userId);
    }

    public long totalWaiting() {
        return waitingQueue.size();
    }

    private static void assertUserId(Long userId) {
        if (userId == null || userId <= 0) {
            throw new CoreException(ErrorType.BAD_REQUEST, "userId 는 양수여야 합니다.");
        }
    }
}
