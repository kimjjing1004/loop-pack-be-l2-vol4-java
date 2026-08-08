package com.loopers.interfaces.api.queue;

import com.loopers.domain.queue.FakeEntryTokenStore;
import com.loopers.domain.queue.FakeWaitingQueue;
import com.loopers.domain.queue.QueueService;
import com.loopers.support.error.CoreException;
import com.loopers.support.error.ErrorType;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class QueueTokenInterceptorTest {

    private FakeWaitingQueue queue;
    private FakeEntryTokenStore tokens;
    private QueueService queueService;
    private QueueTokenInterceptor interceptor;

    @BeforeEach
    void setUp() {
        queue = new FakeWaitingQueue();
        tokens = new FakeEntryTokenStore();
        queueService = new QueueService(queue, tokens);
        interceptor = new QueueTokenInterceptor(queueService);
    }

    private HttpServletRequest req(String userId, String token) {
        HttpServletRequest r = Mockito.mock(HttpServletRequest.class);
        Mockito.when(r.getHeader("X-Loopers-User-Id")).thenReturn(userId);
        Mockito.when(r.getHeader("X-Queue-Token")).thenReturn(token);
        return r;
    }

    @DisplayName("유효한 토큰이면 통과 (true).")
    @Test
    void passesWithValidToken() {
        queueService.enter(100L, 1L);
        queueService.admit(1, Duration.ofMinutes(5));
        String token = tokens.get(100L).orElseThrow();

        boolean allowed = interceptor.preHandle(req("100", token), Mockito.mock(HttpServletResponse.class), null);

        assertThat(allowed).isTrue();
    }

    @DisplayName("토큰 헤더 없으면 TOO_MANY_REQUESTS.")
    @Test
    void missingTokenRejected() {
        assertThatThrownBy(() ->
            interceptor.preHandle(req("100", null), Mockito.mock(HttpServletResponse.class), null)
        )
            .isInstanceOf(CoreException.class)
            .hasFieldOrPropertyWithValue("errorType", ErrorType.TOO_MANY_REQUESTS);
    }

    @DisplayName("잘못된 토큰 값이면 TOO_MANY_REQUESTS.")
    @Test
    void invalidTokenRejected() {
        queueService.enter(100L, 1L);
        queueService.admit(1, Duration.ofMinutes(5));

        assertThatThrownBy(() ->
            interceptor.preHandle(req("100", "not-my-token"), Mockito.mock(HttpServletResponse.class), null)
        )
            .isInstanceOf(CoreException.class)
            .hasFieldOrPropertyWithValue("errorType", ErrorType.TOO_MANY_REQUESTS);
    }

    @DisplayName("잘못된 형식의 userId 헤더는 BAD_REQUEST.")
    @Test
    void malformedUserIdIsBadRequest() {
        assertThatThrownBy(() ->
            interceptor.preHandle(req("abc", "some-token"), Mockito.mock(HttpServletResponse.class), null)
        )
            .isInstanceOf(CoreException.class)
            .hasFieldOrPropertyWithValue("errorType", ErrorType.BAD_REQUEST);
    }
}
