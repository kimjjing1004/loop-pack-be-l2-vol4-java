package com.loopers.domain.queue;

import java.time.Duration;

/**
 * 대기열을 통과해 주문 API 진입 자격을 얻은 사용자에게 발급되는 토큰.
 * <p>
 * TTL 만료 시 자동 소멸 → 이탈한 사용자의 자리를 다음 대기자에게 넘긴다.
 */
public record EntryToken(
    Long userId,
    String value,
    Duration ttl
) {}
