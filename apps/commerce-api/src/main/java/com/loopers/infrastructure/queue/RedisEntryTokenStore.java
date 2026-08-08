package com.loopers.infrastructure.queue;

import com.loopers.config.redis.RedisConfig;
import com.loopers.domain.queue.EntryTokenStore;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

/**
 * Redis String + TTL 로 구현한 입장 토큰 저장소.
 * <p>
 * key: {@value #KEY_PREFIX}{userId}, value = 토큰 UUID.
 * <p>
 * 명령 매핑:
 * <ul>
 *   <li>{@link #issueIfAbsent} → SET NX EX ttl</li>
 *   <li>{@link #get}           → GET</li>
 *   <li>{@link #isValid}       → GET + equals</li>
 *   <li>{@link #revoke}        → DEL</li>
 * </ul>
 * write 는 master, read 는 default(replica-preferred) 로 나눠 read scale 확보.
 */
@Component
public class RedisEntryTokenStore implements EntryTokenStore {

    static final String KEY_PREFIX = "queue:token:";

    private final RedisTemplate<String, String> masterTemplate;
    private final RedisTemplate<String, String> readTemplate;

    public RedisEntryTokenStore(
        @Qualifier(RedisConfig.REDIS_TEMPLATE_MASTER) RedisTemplate<String, String> masterTemplate,
        RedisTemplate<String, String> readTemplate
    ) {
        this.masterTemplate = masterTemplate;
        this.readTemplate = readTemplate;
    }

    @Override
    public Optional<String> issueIfAbsent(Long userId, String token, Duration ttl) {
        Boolean set = masterTemplate.opsForValue().setIfAbsent(key(userId), token, ttl);
        return Boolean.TRUE.equals(set) ? Optional.of(token) : Optional.empty();
    }

    @Override
    public Optional<String> get(Long userId) {
        return Optional.ofNullable(readTemplate.opsForValue().get(key(userId)));
    }

    @Override
    public boolean isValid(Long userId, String token) {
        if (token == null || token.isBlank()) return false;
        // 검증은 stale replica 로 하지 않고 master 에서 조회 — 재발급 직후 갭 방지
        String stored = masterTemplate.opsForValue().get(key(userId));
        return token.equals(stored);
    }

    @Override
    public void revoke(Long userId) {
        masterTemplate.delete(key(userId));
    }

    private static String key(Long userId) {
        return KEY_PREFIX + userId;
    }
}
