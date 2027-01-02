package com.ecommerce.refund.dto.event;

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
