package com.ecommerce.payment.client;

import com.ecommerce.payment.dto.OrderClientResponse;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "order-service",
        url = "${services.order.url}"
)
public interface OrderServiceClient {

    /** Retrieves order details from Order Service. */
    @GetMapping("/api/orders/{orderId}")
    OrderClientResponse getOrder(@PathVariable("orderId") Long orderId);
}