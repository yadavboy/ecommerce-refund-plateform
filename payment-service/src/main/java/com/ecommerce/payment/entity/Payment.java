package com.ecommerce.payment.entity;

import com.ecommerce.payment.enums.PaymentMethod;
import com.ecommerce.payment.enums.PaymentStatus;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "payments",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payment_order_id",
                        columnNames = "order_id"
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long paymentId;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus status;

    @Column(unique = true, length = 100)
    private String transactionReference;

    @Column(length = 500)
    private String failureReason;

    // Records when payment initiation was persisted.
    @Column(nullable = false, updatable = false, columnDefinition = "TIMESTAMP(6)")
    private Instant paymentInitiatedAt;

    // Records when payment successfully completed.
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant paymentCompletedAt;

    // Records when payment failed.
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant paymentFailedAt;

    /**
     * Initializes payment status and initiation timestamp.
     */
    @PrePersist
    public void prePersist() {

        this.paymentInitiatedAt = Instant.now();

        if (this.status == null) {
            this.status = PaymentStatus.PENDING;
        }
    }
}