package com.ecommerce.order.mapper;

import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class OrderMapper {

    public OrderResponse toResponse(Order order) {

        if (order == null) {
            return null;
        }

        List<OrderResponse.OrderItemResponse> items =
                order.getOrderItems()
                        .stream()
                        .map(this::toItemResponse)
                        .toList();

        return OrderResponse.builder()
                .orderId(order.getOrderId())
                .memberId(order.getMemberId())
                .totalAmount(order.getTotalAmount())
                .refundedAmount(
                        order.getRefundedAmount() != null
                                ? order.getRefundedAmount()
                                : BigDecimal.ZERO
                )
                .status(order.getStatus())
                .orderCreatedAt(order.getOrderCreatedAt())
                .orderConfirmedAt(order.getOrderConfirmedAt())
                .orderCancelledAt(order.getOrderCancelledAt())
                .orderCompletedAt(order.getOrderCompletedAt())
                .items(items)
                .build();
    }

    private OrderResponse.OrderItemResponse toItemResponse(OrderItem item) {

        return OrderResponse.OrderItemResponse.builder()
                .productId(item.getProductId())
                .productName(item.getProductName())
                .quantity(item.getQuantity())
                .unitPrice(item.getUnitPrice())
                .subTotal(item.getSubTotal())
                .build();
    }
}