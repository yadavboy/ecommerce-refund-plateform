package com.ecommerce.order.entity;

import com.ecommerce.order.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long orderId;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal refundedAmount = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private OrderStatus status;

    /**
     * Records when the order was initially created.
     */
    @Column(nullable = false, updatable = false,
            columnDefinition = "TIMESTAMP(6)")
    private Instant orderCreatedAt;

    /**
     * Records when the order was confirmed after successful payment.
     */
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant orderConfirmedAt;

    /**
     * Records when the order was cancelled.
     */
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant orderCancelledAt;

    /**
     * Records when the order was successfully completed.
     */
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant orderCompletedAt;

    @OneToMany(
            mappedBy = "order",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @Builder.Default
    private List<OrderItem> orderItems = new ArrayList<>();

    /**
     * Sets default order status and creation timestamp.
     */
    @PrePersist
    public void prePersist() {
        this.orderCreatedAt = Instant.now();

        if (this.status == null) {
            this.status = OrderStatus.CREATED;
        }
    }

    /**
     * Adds an item and maintains the bidirectional relationship.
     */
    public void addOrderItem(OrderItem item) {
        orderItems.add(item);
        item.setOrder(this);
    }
}