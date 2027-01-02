package com.ecommerce.refund.dto.response;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long paymentId,
        Long orderId,
        Long memberId,
        BigDecimal amount,
        String paymentMethod,
        String status,
        String transactionReference,
        String failureReason,
        Instant paymentInitiatedAt,
        Instant paymentCompletedAt,
        Instant paymentFailedAt
) {
}