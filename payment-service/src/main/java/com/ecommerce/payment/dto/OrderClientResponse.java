package com.ecommerce.payment.dto;

import com.ecommerce.payment.enums.OrderStatus;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class OrderClientResponse {

    private Long orderId;
    private Long memberId;
    private BigDecimal totalAmount;
    private OrderStatus status;
}