package com.ecommerce.order.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record RefundEvent(
        String eventId,
        String eventType,
        Long refundId,
        Long orderId,
        Long paymentId,
        Long memberId,
        BigDecimal refundAmount,
        Instant occurredAt
) {
}