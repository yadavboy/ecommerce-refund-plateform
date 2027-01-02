package com.ecommerce.refund.dto.response;

import com.ecommerce.refund.enums.RefundStatus;
import com.ecommerce.refund.enums.RefundType;

import java.math.BigDecimal;
import java.time.Instant;

public record RefundResponse(
    Long refundId,
    Long orderId,
    Long paymentId,
    Long memberId,
    BigDecimal refundAmount,
    RefundType refundType,
    RefundStatus refundStatus,
    String reason,
    Instant refundInitiatedAt,
    Instant refundCompletedAt,
    Instant createdAt,
    Instant updatedAt
) {}
