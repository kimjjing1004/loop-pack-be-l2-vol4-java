package com.loopers.domain.queue;

import java.time.Duration;
import java.util.Optional;

/**
 * 입장 토큰 저장소 포트 — Redis String + TTL 을 추상화.
 * <p>
 * <b>SET NX</b> 시맨틱: 같은 userId 에 대해 이미 유효 토큰이 있으면 새로 발급하지 않는다.
 * 이는 스케줄러 재실행 / 사용자 재요청으로 토큰이 갱신되는 것을 방지 (기존 토큰 유효 시간 유지).
 */
public interface EntryTokenStore {

    /**
     * 발급. 이미 존재하면 발급하지 않고 empty 반환 (SET NX 시맨틱).
     * @return 신규 발급된 토큰 값 (실패 시 empty)
     */
    Optional<String> issueIfAbsent(Long userId, String token, Duration ttl);

    /**
     * 현재 저장된 토큰 값 조회.
     */
    Optional<String> get(Long userId);

    /**
     * 토큰 검증 — 저장된 값과 일치하고 아직 살아있어야 true.
     */
    boolean isValid(Long userId, String token);

    /**
     * 토큰 삭제 (주문 완료 후 호출).
     */
    void revoke(Long userId);
}
