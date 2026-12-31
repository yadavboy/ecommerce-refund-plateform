package com.ecommerce.payment.dto;

import com.ecommerce.payment.enums.PaymentMethod;
import com.ecommerce.payment.enums.PaymentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Represents a payment-related event exchanged through Kafka.
 */
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentEvent {

    /**
     * Unique identifier for this event.
     */
    private String eventId;

    private Long paymentId;

    private Long orderId;

    private Long memberId;

    private BigDecimal amount;

    private PaymentMethod paymentMethod;

    private PaymentStatus status;

    // Actual time when this payment event occurred.
    private Instant eventTime;

    private String failureReason;
}