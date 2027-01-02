package com.ecommerce.order.consumer;

import com.ecommerce.order.dto.RefundEvent;
import com.ecommerce.order.entity.Order;
import com.ecommerce.order.entity.ProcessedEvent;
import com.ecommerce.order.enums.OrderStatus;
import com.ecommerce.order.repository.OrderRepository;
import com.ecommerce.order.repository.ProcessedEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderRefundEventConsumer {

    private final OrderRepository orderRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Handles successful refund events.
     */
    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(
                    delay = 2000,
                    multiplier = 2.0
            ),
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
            topics = "${app.kafka.topics.refund-completed}",
            groupId = "order-refund-result-group"
    )
    @Transactional
    public void handleRefundCompleted(String message) throws Exception {

        RefundEvent event = objectMapper.readValue(
                message,
                RefundEvent.class
        );

        log.info("Received refund-completed event: {}", event);

        processRefundEvent(event, true);
    }

    /**
     * Handles failed refund events.
     */
    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(
                    delay = 2000,
                    multiplier = 2.0
            ),
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
            topics = "${app.kafka.topics.refund-failed}",
            groupId = "order-refund-result-group"
    )
    @Transactional
    public void handleRefundFailed(String message) throws Exception {

        RefundEvent event = objectMapper.readValue(
                message,
                RefundEvent.class
        );

        log.info("Received refund-failed event: {}", event);

        processRefundEvent(event, false);
    }

    /**
     * Processes refund events with database locking and idempotency.
     */
    private void processRefundEvent(
            RefundEvent event,
            boolean refundSuccessful
    ) {

        validateEvent(event);

        Order order = orderRepository.findByIdForUpdate(event.orderId())
                .orElseThrow(() -> new IllegalStateException(
                        "Order not found: " + event.orderId()
                ));

        // Idempotency check.
        if (processedEventRepository.existsByEventId(event.eventId())) {

            log.info(
                    "Refund event {} already processed. Ignoring duplicate.",
                    event.eventId()
            );

            return;
        }

        // Validate that the event belongs to the correct order.
        if (!order.getMemberId().equals(event.memberId())) {
            throw new IllegalStateException(
                    "Member mismatch for order " + event.orderId()
            );
        }

        // Failed refunds do not change order status or refunded amount.
        if (!refundSuccessful) {

            log.warn(
                    "Refund failed for order {}. Current status remains {}",
                    order.getOrderId(),
                    order.getStatus()
            );

            saveProcessedEvent(event);
            return;
        }

        // Validate current order status.
        if (order.getStatus() != OrderStatus.CONFIRMED
                && order.getStatus() != OrderStatus.COMPLETED
                && order.getStatus() != OrderStatus.PARTIALLY_REFUNDED
                && order.getStatus() != OrderStatus.CANCELLED) {

            throw new IllegalStateException(
                    "Cannot process successful refund for order "
                            + order.getOrderId()
                            + " with status "
                            + order.getStatus()
            );
        }

        BigDecimal currentRefundedAmount =
                order.getRefundedAmount() == null
                        ? BigDecimal.ZERO
                        : order.getRefundedAmount();

        BigDecimal newRefundedAmount =
                currentRefundedAmount.add(event.refundAmount());

        // Prevent cumulative refund from exceeding order total.
        if (newRefundedAmount.compareTo(order.getTotalAmount()) > 0) {

            throw new IllegalStateException(
                    "Refund amount exceeds order total for order "
                            + order.getOrderId()
            );
        }

        order.setRefundedAmount(newRefundedAmount);

        if (newRefundedAmount.compareTo(order.getTotalAmount()) == 0) {
            order.setStatus(OrderStatus.REFUNDED);
        } else {
            order.setStatus(OrderStatus.PARTIALLY_REFUNDED);
        }

        orderRepository.save(order);

        // Save processed event in the same database transaction.
        saveProcessedEvent(event);

        log.info(
                "Order {} updated successfully. Status={}, RefundedAmount={}",
                order.getOrderId(),
                order.getStatus(),
                order.getRefundedAmount()
        );
    }

    /**
     * Validates incoming refund event.
     */
    private void validateEvent(RefundEvent event) {

        if (event == null
                || event.eventId() == null
                || event.eventId().isBlank()
                || event.eventType() == null
                || event.eventType().isBlank()
                || event.refundId() == null
                || event.orderId() == null
                || event.memberId() == null
                || event.refundAmount() == null
                || event.refundAmount().compareTo(BigDecimal.ZERO) <= 0) {

            throw new IllegalArgumentException(
                    "Invalid refund event received"
            );
        }
    }

    /**
     * Saves processed event for idempotency.
     */
    private void saveProcessedEvent(RefundEvent event) {

        ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventId(event.eventId())
                .eventType(event.eventType())
                .aggregateId(event.orderId())
                .processedAt(Instant.now())
                .build();

        processedEventRepository.save(processedEvent);
    }

    /**
     * Handles messages that fail all retry attempts.
     */
    @DltHandler
    public void handleRefundDlt(String message) {

        log.error(
                "Refund event moved to DLT after exhausting retries. Message: {}",
                message
        );
    }
}