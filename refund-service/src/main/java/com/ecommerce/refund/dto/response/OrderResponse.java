package com.ecommerce.refund.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long orderId,
        Long memberId,
        BigDecimal totalAmount,
        String status,
        Instant orderCreatedAt,
        Instant orderConfirmedAt,
        Instant orderCancelledAt,
        Instant orderCompletedAt,
        List<OrderItemResponse> items
) {
}