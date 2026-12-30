package com.ecommerce.order.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductClientResponse {

    private Long productId;
    private String productName;
    private BigDecimal price;
    private Integer availableQuantity;
    private String status;
}