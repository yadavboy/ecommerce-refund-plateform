package com.ecommerce.order.controller;

import com.ecommerce.order.dto.OrderRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.service.OrderService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
@Validated
public class OrderController {

    private final OrderService orderService;

    /** Creates a new order for a member. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse createOrder(
            @Valid @RequestBody OrderRequest request) {

        return orderService.createOrder(request);
    }

    /** Retrieves order details using order ID. */
    @GetMapping("/{orderId}")
    public OrderResponse getOrder(
            @PathVariable("orderId") Long orderId) {

        return orderService.getOrder(orderId);
    }

    /** Retrieves all orders placed by a member. */
    @GetMapping("/member/{memberId}")
    public List<OrderResponse> getOrdersByMember(
            @PathVariable("memberId") Long memberId) {

        return orderService.getOrdersByMember(memberId);
    }
}