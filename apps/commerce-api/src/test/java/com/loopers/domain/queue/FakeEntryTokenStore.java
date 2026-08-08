package com.loopers.domain.queue;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * TTL 기반 토큰 저장소 Fake. 시간은 외부에서 주입한 supplier 로 조작 가능.
 */
public class FakeEntryTokenStore implements EntryTokenStore {

    private final Map<Long, Entry> store = new HashMap<>();
    private Instant now = Instant.EPOCH;

    /** 테스트에서 시간을 앞으로 밀 때 사용. */
    public void advance(Duration duration) {
        this.now = this.now.plus(duration);
        purgeExpired();
    }

    public void setNow(Instant now) {
        this.now = now;
        purgeExpired();
    }

    @Override
    public Optional<String> issueIfAbsent(Long userId, String token, Duration ttl) {
        purgeExpired();
        if (store.containsKey(userId)) return Optional.empty();
        store.put(userId, new Entry(token, now.plus(ttl)));
        return Optional.of(token);
    }

    @Override
    public Optional<String> get(Long userId) {
        purgeExpired();
        Entry e = store.get(userId);
        return e == null ? Optional.empty() : Optional.of(e.token);
    }

    @Override
    public boolean isValid(Long userId, String token) {
        return get(userId).filter(t -> t.equals(token)).isPresent();
    }

    @Override
    public void revoke(Long userId) {
        store.remove(userId);
    }

    private void purgeExpired() {
        store.entrySet().removeIf(e -> !e.getValue().expiresAt.isAfter(now));
    }

    private record Entry(String token, Instant expiresAt) {}
}
