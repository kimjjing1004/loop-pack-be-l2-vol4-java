package com.loopers.interfaces.api.order;

import com.loopers.application.order.OrderCriteria;
import com.loopers.application.order.OrderFacade;
import com.loopers.application.order.OrderInfo;
import com.loopers.domain.queue.QueueService;
import com.loopers.interfaces.api.ApiResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/orders")
public class OrderV1Controller {

    private final OrderFacade orderFacade;
    private final QueueService queueService;

    /**
     * 주문 생성. 대기열 관문 인터셉터에서 이미 토큰이 검증된 상태.
     * 성공 응답 후 토큰을 회수해 자리를 다음 대기자에게 넘긴다.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<OrderV1Dto.OrderResponse> create(
        @RequestHeader("X-Loopers-User-Id") Long userId,
        @RequestBody OrderV1Dto.CreateOrderRequest request
    ) {
        OrderInfo info = orderFacade.placeOrder(new OrderCriteria.Create(
            userId, request.toDomain(), request.userCouponId()
        ));
        queueService.releaseToken(userId);
        return ApiResponse.success(OrderV1Dto.OrderResponse.from(info));
    }

    @GetMapping("/{orderId}")
    public ApiResponse<OrderV1Dto.OrderResponse> get(@PathVariable("orderId") Long orderId) {
        return ApiResponse.success(OrderV1Dto.OrderResponse.from(orderFacade.getOrder(orderId)));
    }

    @GetMapping("/mine")
    public ApiResponse<List<OrderV1Dto.OrderResponse>> mine(
        @RequestHeader("X-Loopers-User-Id") Long userId
    ) {
        List<OrderInfo> orders = orderFacade.getMyOrders(userId);
        return ApiResponse.success(orders.stream().map(OrderV1Dto.OrderResponse::from).toList());
    }
}
