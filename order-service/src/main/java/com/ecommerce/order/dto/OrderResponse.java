package com.ecommerce.order.dto;

import com.ecommerce.order.enums.OrderStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Getter
@Builder
public class OrderResponse {

    private Long orderId;

    private Long memberId;

    private BigDecimal totalAmount;

    private BigDecimal refundedAmount;

    private OrderStatus status;

    private Instant orderCreatedAt;

    private Instant orderConfirmedAt;

    private Instant orderCancelledAt;

    private Instant orderCompletedAt;

    private List<OrderItemResponse> items;

    @Getter
    @Builder
    public static class OrderItemResponse {

        private Long productId;

        private String productName;

        private Integer quantity;

        private BigDecimal unitPrice;

        private BigDecimal subTotal;
    }
}