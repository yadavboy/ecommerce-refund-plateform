package com.ecommerce.order.service.impl;

import com.ecommerce.order.client.MemberServiceClient;
import com.ecommerce.order.client.ProductServiceClient;
import com.ecommerce.order.dto.OrderItemRequest;
import com.ecommerce.order.dto.OrderRequest;
import com.ecommerce.order.dto.OrderResponse;
import com.ecommerce.order.dto.ProductClientResponse;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.OrderItem;
import com.ecommerce.order.enums.OrderStatus;
import com.ecommerce.order.exception.InvalidOrderException;
import com.ecommerce.order.exception.OrderNotFoundException;
import com.ecommerce.order.exception.ServiceCommunicationException;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.order.service.OrderService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final MemberServiceClient memberServiceClient;
    private final ProductServiceClient productServiceClient;

    /**
     * Creates an order after validating member and product details.
     */
    @Override
    public OrderResponse createOrder(OrderRequest request) {

        try {
            // Validate member.
            Boolean memberValid =
                    memberServiceClient.validateMember(request.getMemberId());

            if (!Boolean.TRUE.equals(memberValid)) {
                throw new InvalidOrderException(
                        "Member is inactive or not eligible to place an order");
            }

            // Prevent duplicate product entries in the same order.
            Set<Long> productIds = new HashSet<>();

            Order order = Order.builder()
                    .memberId(request.getMemberId())
                    .totalAmount(BigDecimal.ZERO)
                    .status(OrderStatus.CREATED)
                    .build();

            BigDecimal totalAmount = BigDecimal.ZERO;

            for (OrderItemRequest itemRequest : request.getItems()) {

                if (!productIds.add(itemRequest.getProductId())) {
                    throw new InvalidOrderException(
                            "Duplicate product ID: " + itemRequest.getProductId());
                }

                // Retrieve product details.
                ProductClientResponse product =
                        productServiceClient.getProduct(itemRequest.getProductId());

                if (product == null || product.getPrice() == null) {
                    throw new InvalidOrderException(
                            "Invalid product details for ID: "
                                    + itemRequest.getProductId());
                }

                // Check product status.
                if (!"ACTIVE".equalsIgnoreCase(product.getStatus())) {
                    throw new InvalidOrderException(
                            "Product is not active: " + product.getProductId());
                }

                // Check available quantity.
                Boolean available = productServiceClient.checkAvailability(
                        itemRequest.getProductId(),
                        itemRequest.getQuantity());

                if (!Boolean.TRUE.equals(available)) {
                    throw new InvalidOrderException(
                            "Insufficient stock for product: "
                                    + product.getProductName());
                }

                // Calculate item subtotal using the actual product price.
                BigDecimal subTotal = product.getPrice()
                        .multiply(BigDecimal.valueOf(itemRequest.getQuantity()));

                OrderItem orderItem = OrderItem.builder()
                        .productId(product.getProductId())
                        .productName(product.getProductName())
                        .quantity(itemRequest.getQuantity())
                        .unitPrice(product.getPrice())
                        .subTotal(subTotal)
                        .build();

                order.addOrderItem(orderItem);

                totalAmount = totalAmount.add(subTotal);
            }

            order.setTotalAmount(totalAmount);

            // Save order and its items together.
            Order savedOrder = orderRepository.save(order);

            return mapToResponse(savedOrder);

        } catch (FeignException ex) {
            throw new ServiceCommunicationException(
                    "Unable to communicate with Member or Product Service. "
                            + "Please try again later.");
        }
    }

    /**
     * Retrieves order details using order ID.
     */
    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        return mapToResponse(order);
    }

    /**
     * Retrieves all orders placed by a member.
     */
    @Override
    @Transactional(readOnly = true)
    public List<OrderResponse> getOrdersByMember(Long memberId) {

        // Keeps the JPA session open while mapping lazy-loaded order items.
        return orderRepository.findByMemberId(memberId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Converts an order entity into its response DTO.
     */
    private OrderResponse mapToResponse(Order order) {

        List<OrderResponse.OrderItemResponse> items =
                order.getOrderItems()
                        .stream()
                        .map(item -> OrderResponse.OrderItemResponse.builder()
                                .productId(item.getProductId())
                                .productName(item.getProductName())
                                .quantity(item.getQuantity())
                                .unitPrice(item.getUnitPrice())
                                .subTotal(item.getSubTotal())
                                .build())
                        .toList();

        return OrderResponse.builder()
                .orderId(order.getOrderId())
                .memberId(order.getMemberId())
                .totalAmount(order.getTotalAmount())
                .status(order.getStatus())
                .orderCreatedAt(order.getOrderCreatedAt())
                .orderConfirmedAt(order.getOrderConfirmedAt())
                .orderCancelledAt(order.getOrderCancelledAt())
                .orderCompletedAt(order.getOrderCompletedAt())
                .items(items)
                .build();
    }
}