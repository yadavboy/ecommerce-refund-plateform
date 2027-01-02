package com.ecommerce.order.consumer;

import com.ecommerce.order.dto.PaymentEvent;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.enums.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderPaymentEventConsumer {

    private final OrderRepository orderRepository;
    private final ObjectMapper objectMapper;

    /**
     * Handles successful payment events and confirms the order.
     */
    @KafkaListener(
            topics = "${app.kafka.topics.payment-completed}",
            groupId = "order-payment-result-group"
    )
    @Transactional
    public void handlePaymentCompleted(String message) {

        try {
            PaymentEvent event =
                    objectMapper.readValue(message, PaymentEvent.class);

            log.info("Received payment-completed event: {}", event);

            updateOrderStatus(event, OrderStatus.CONFIRMED);

        } catch (Exception exception) {
            log.error("Failed to process payment-completed event: {}",
                    message, exception);

            throw new IllegalStateException(
                    "Payment completed event processing failed",
                    exception
            );
        }
    }

    /**
     * Handles failed payment events and cancels the order.
     */
    @KafkaListener(
            topics = "${app.kafka.topics.payment-failed}",
            groupId = "order-payment-result-group"
    )
    @Transactional
    public void handlePaymentFailed(String message) {

        try {
            PaymentEvent event =
                    objectMapper.readValue(message, PaymentEvent.class);

            log.info("Received payment-failed event: {}", event);

            updateOrderStatus(event, OrderStatus.CANCELLED);

        } catch (Exception exception) {
            log.error("Failed to process payment-failed event: {}",
                    message, exception);

            throw new IllegalStateException(
                    "Payment failed event processing failed",
                    exception
            );
        }
    }

    /**
     * Updates order status and its corresponding lifecycle timestamp
     * while preventing duplicate or conflicting updates.
     */
    private void updateOrderStatus(
            PaymentEvent event,
            OrderStatus targetStatus) {

        Order order = orderRepository.findById(event.getOrderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.getOrderId()
                ));

        // Ignore duplicate events.
        if (order.getStatus() == targetStatus) {
            log.info(
                    "Order {} already has status {}. Ignoring duplicate event.",
                    order.getOrderId(),
                    targetStatus
            );
            return;
        }

        // Do not overwrite an order that has already reached another state.
        if (order.getStatus() != OrderStatus.CREATED) {
            log.warn(
                    "Ignoring payment event for order {} because current status is {}",
                    order.getOrderId(),
                    order.getStatus()
            );
            return;
        }

        Instant transitionTime = Instant.now();

        order.setStatus(targetStatus);

        if (targetStatus == OrderStatus.CONFIRMED) {
            order.setOrderConfirmedAt(transitionTime);
        } else if (targetStatus == OrderStatus.CANCELLED) {
            order.setOrderCancelledAt(transitionTime);
        }

        orderRepository.save(order);

        log.info(
                "Order {} updated successfully to {} at {}",
                order.getOrderId(),
                targetStatus,
                transitionTime
        );
    }
}