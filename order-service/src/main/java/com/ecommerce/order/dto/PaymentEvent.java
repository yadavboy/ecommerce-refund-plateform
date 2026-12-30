package com.ecommerce.order.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a payment result event received from Payment Service.
 */
@Data
public class PaymentEvent {

    private Long paymentId;
    private Long orderId;
    private Long memberId;
    private BigDecimal amount;
    private String paymentMethod;
    private String status;
    private LocalDateTime eventTime;
    private String failureReason;
}