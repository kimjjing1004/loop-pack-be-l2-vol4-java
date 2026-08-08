package com.loopers.interfaces.api.order;

import com.loopers.application.order.OrderInfo;
import com.loopers.domain.order.OrderLine;
import com.loopers.domain.order.OrderStatus;

import java.util.List;

public final class OrderV1Dto {

    private OrderV1Dto() {}

    public record CreateOrderRequest(List<OrderLineRequest> lines, Long userCouponId) {
        public List<OrderLine> toDomain() {
            return lines.stream()
                .map(l -> new OrderLine(l.productId(), l.quantity()))
                .toList();
        }
    }

    public record OrderLineRequest(Long productId, Integer quantity) {}

    public record OrderResponse(
        Long id,
        Long userId,
        OrderStatus status,
        Long originalPrice,
        Long discountAmount,
        Long finalPrice,
        Long userCouponId,
        List<OrderItemResponse> items
    ) {
        public static OrderResponse from(OrderInfo info) {
            return new OrderResponse(
                info.id(),
                info.userId(),
                info.status(),
                info.originalPrice(),
                info.discountAmount(),
                info.finalPrice(),
                info.userCouponId(),
                info.items().stream().map(OrderItemResponse::from).toList()
            );
        }
    }

    public record OrderItemResponse(
        Long id,
        Long productId,
        String productName,
        String brandName,
        Long price,
        Integer quantity,
        String imageUrl,
        Long subtotal
    ) {
        static OrderItemResponse from(OrderInfo.OrderItemInfo item) {
            return new OrderItemResponse(
                item.id(),
                item.productId(),
                item.productName(),
                item.brandName(),
                item.price(),
                item.quantity(),
                item.imageUrl(),
                item.subtotal()
            );
        }
    }
}
