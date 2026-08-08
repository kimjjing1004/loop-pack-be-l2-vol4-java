package com.loopers.infrastructure.queue;

import com.loopers.config.redis.RedisConfig;
import com.loopers.domain.queue.WaitingQueue;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.OptionalInt;
import java.util.Set;

/**
 * Redis Sorted Set 기반 대기열.
 * <p>
 * key: {@value KEY}. member = userId(String), score = 진입 nano timestamp.
 * <p>
 * 명령 매핑:
 * <ul>
 *   <li>{@link #enter}   → ZADD NX (이미 있으면 score 유지 = 순번 보존)</li>
 *   <li>{@link #rankOf}  → ZRANK</li>
 *   <li>{@link #size}    → ZCARD</li>
 *   <li>{@link #popNext} → ZPOPMIN (원자적으로 앞에서 N개 제거+반환)</li>
 *   <li>{@link #leave}   → ZREM</li>
 * </ul>
 * Ranking/pop 은 <b>master</b> RedisTemplate 를 쓴다 — replica 지연으로 순번이 요동치는 것을 방지.
 */
@Component
public class RedisWaitingQueue implements WaitingQueue {

    static final String KEY = "queue:waiting";

    private final RedisTemplate<String, String> redisTemplate;

    public RedisWaitingQueue(
        @Qualifier(RedisConfig.REDIS_TEMPLATE_MASTER) RedisTemplate<String, String> redisTemplate
    ) {
        this.redisTemplate = redisTemplate;
    }

    @Override
    public boolean enter(Long userId, long score) {
        Boolean added = redisTemplate.opsForZSet().addIfAbsent(KEY, String.valueOf(userId), score);
        return Boolean.TRUE.equals(added);
    }

    @Override
    public OptionalInt rankOf(Long userId) {
        Long rank = redisTemplate.opsForZSet().rank(KEY, String.valueOf(userId));
        return rank == null ? OptionalInt.empty() : OptionalInt.of(rank.intValue());
    }

    @Override
    public long size() {
        Long size = redisTemplate.opsForZSet().zCard(KEY);
        return size == null ? 0L : size;
    }

    @Override
    public List<Long> popNext(int count) {
        if (count <= 0) return List.of();
        Set<ZSetOperations.TypedTuple<String>> popped = redisTemplate.opsForZSet().popMin(KEY, count);
        if (popped == null || popped.isEmpty()) return List.of();
        return popped.stream()
            .sorted((a, b) -> Double.compare(
                a.getScore() == null ? 0 : a.getScore(),
                b.getScore() == null ? 0 : b.getScore()))
            .map(ZSetOperations.TypedTuple::getValue)
            .filter(v -> v != null)
            .map(Long::parseLong)
            .toList();
    }

    @Override
    public boolean leave(Long userId) {
        Long removed = redisTemplate.opsForZSet().remove(KEY, String.valueOf(userId));
        return removed != null && removed > 0;
    }
}
