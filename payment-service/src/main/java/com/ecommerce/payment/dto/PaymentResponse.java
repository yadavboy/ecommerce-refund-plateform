package com.ecommerce.payment.dto;

import com.ecommerce.payment.enums.PaymentMethod;
import com.ecommerce.payment.enums.PaymentStatus;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;

@Getter
@Builder
public class PaymentResponse {

    private Long paymentId;
    private Long orderId;
    private Long memberId;
    private BigDecimal amount;
    private PaymentMethod paymentMethod;
    private PaymentStatus status;
    private String transactionReference;
    private String failureReason;

    // Time when payment initiation was persisted.
    private Instant paymentInitiatedAt;

    // Time when payment successfully completed.
    private Instant paymentCompletedAt;

    // Time when payment failed.
    private Instant paymentFailedAt;
}