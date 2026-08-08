package com.loopers.interfaces.api.queue;

import com.loopers.application.queue.QueueFacade;
import com.loopers.application.queue.QueueInfo;
import com.loopers.interfaces.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/queue")
public class QueueV1Controller {

    private final QueueFacade queueFacade;

    /**
     * 대기열 진입. 이미 대기 중이거나 토큰 보유 시에도 현재 상태를 그대로 응답 (멱등).
     */
    @PostMapping("/enter")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<QueueV1Dto.QueueResponse> enter(
        @RequestHeader("X-Loopers-User-Id") Long userId
    ) {
        QueueInfo info = queueFacade.enter(userId);
        return ApiResponse.success(QueueV1Dto.QueueResponse.from(info));
    }

    /**
     * 순번 + 예상 대기 시간 + (발급됐다면) 토큰 조회.
     * Polling 대상.
     */
    @GetMapping("/position")
    public ApiResponse<QueueV1Dto.QueueResponse> position(
        @RequestHeader("X-Loopers-User-Id") Long userId
    ) {
        QueueInfo info = queueFacade.position(userId);
        return ApiResponse.success(QueueV1Dto.QueueResponse.from(info));
    }

    /**
     * 전체 대기 인원 (관리/디버깅 용).
     */
    @GetMapping("/total")
    public ApiResponse<QueueV1Dto.TotalWaitingResponse> total() {
        return ApiResponse.success(new QueueV1Dto.TotalWaitingResponse(queueFacade.totalWaiting()));
    }
}
