package com.ecommerce.order.service;

import com.ecommerce.order.dto.OrderRequest;
import com.ecommerce.order.dto.OrderResponse;

import java.util.List;

public interface OrderService {

    /** Creates an order after validating member and product details. */
    OrderResponse createOrder(OrderRequest request);

    /** Retrieves order details using order ID. */
    OrderResponse getOrder(Long orderId);

    /** Retrieves all orders placed by a member. */
    List<OrderResponse> getOrdersByMember(Long memberId);
}