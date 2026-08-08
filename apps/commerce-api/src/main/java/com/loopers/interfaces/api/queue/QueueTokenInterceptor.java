package com.loopers.interfaces.api.queue;

import com.loopers.domain.queue.QueueService;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 주문 API 앞 관문 — 유효한 입장 토큰이 있어야 통과.
 * <p>
 * 검증 실패 시 HTTP 429(TOO_MANY_REQUESTS) 로 응답 유도.
 * <br>토큰 회수(revoke)는 여기서 하지 않고 주문 완료 이후 (Facade 에서) 실행 —
 * 인터셉터 시점에 revoke 하면 주문 처리 도중 실패 시 자리를 잃음.
 */
@RequiredArgsConstructor
@Component
public class QueueTokenInterceptor implements HandlerInterceptor {

    static final String HEADER_USER_ID = "X-Loopers-User-Id";
    static final String HEADER_TOKEN = "X-Queue-Token";

    private final QueueService queueService;

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String userIdHeader = request.getHeader(HEADER_USER_ID);
        String token = request.getHeader(HEADER_TOKEN);
        if (userIdHeader == null || token == null || token.isBlank()) {
            throw new CoreException(ErrorType.TOO_MANY_REQUESTS,
                "대기열 통과 토큰이 필요합니다. GET /api/v1/queue/position 으로 발급 여부를 확인하세요.");
        }
        Long userId;
        try {
            userId = Long.parseLong(userIdHeader);
        } catch (NumberFormatException e) {
            throw new CoreException(ErrorType.BAD_REQUEST, "X-Loopers-User-Id 헤더가 잘못되었습니다.");
        }
        if (!queueService.validateToken(userId, token)) {
            throw new CoreException(ErrorType.TOO_MANY_REQUESTS,
                "입장 토큰이 유효하지 않습니다. 대기열에 재진입하세요.");
        }
        return true;
    }
}
