package com.ecommerce.refund.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record RefundRequest(

    @NotNull
    Long orderId,

    @NotNull
    Long paymentId,

    @NotNull
    Long memberId,

    @NotNull
    @DecimalMin("0.01")
    BigDecimal refundAmount,

    @NotBlank
    String idempotencyKey,

    String reason

) {}
