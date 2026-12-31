package com.ecommerce.payment.service.impl;

import com.ecommerce.payment.client.OrderServiceClient;
import com.ecommerce.payment.dto.OrderClientResponse;
import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.dto.PaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.entity.OutboxEvent;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.enums.OrderStatus;
import com.ecommerce.payment.enums.PaymentStatus;
import com.ecommerce.payment.exception.DuplicatePaymentException;
import com.ecommerce.payment.exception.InvalidPaymentException;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.repository.OutboxEventRepository;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.service.PaymentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderServiceClient orderServiceClient;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    /**
     * Validates an order, creates a payment and saves its Kafka event
     * in the Outbox within the same database transaction.
     */
    @Override
    @Transactional
    public PaymentResponse initiatePayment(PaymentRequest request) {

        OrderClientResponse order;

        // Step 1: Validate order using Order Service.
        try {
            order = orderServiceClient.getOrder(request.getOrderId());

        } catch (FeignException.NotFound ex) {
            throw new InvalidPaymentException(
                    "Order not found: " + request.getOrderId());

        } catch (FeignException ex) {
            log.error("Unable to communicate with Order Service", ex);

            throw new InvalidPaymentException(
                    "Order Service is currently unavailable");
        }

        if (order.getStatus() != OrderStatus.CREATED) {
            throw new InvalidPaymentException(
                    "Payment can only be initiated for CREATED orders");
        }

        if (order.getMemberId() == null
                || order.getTotalAmount() == null
                || order.getTotalAmount().signum() <= 0) {

            throw new InvalidPaymentException(
                    "Invalid order payment details");
        }

        // Step 2: Check duplicate payment.
        if (paymentRepository.existsByOrderId(request.getOrderId())) {
            throw new DuplicatePaymentException(
                    "Payment already exists for order: " + request.getOrderId());
        }

        // Step 3: Create payment record.
        Payment payment = Payment.builder()
                .orderId(order.getOrderId())
                .memberId(order.getMemberId())
                .amount(order.getTotalAmount())
                .paymentMethod(request.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .build();

        try {
            payment = paymentRepository.saveAndFlush(payment);

        } catch (DataIntegrityViolationException ex) {
            // Database unique constraint protects concurrent requests.
            throw new DuplicatePaymentException(
                    "Payment already exists for order: " + request.getOrderId());
        }

        // Step 4: Generate unique event ID.
        String eventId = UUID.randomUUID().toString();

        // Step 5: Build payment event.
        PaymentEvent event = PaymentEvent.builder()
                .eventId(eventId)
                .paymentId(payment.getPaymentId())
                .orderId(payment.getOrderId())
                .memberId(payment.getMemberId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .eventTime(Instant.now())
                .build();

        // Step 6: Serialize event into JSON.
        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);

        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Unable to serialize payment event", ex);
        }

        // Step 7: Save event in Outbox table.
        OutboxEvent outboxEvent = OutboxEvent.builder()
                .eventId(eventId)
                .aggregateType("PAYMENT")
                .aggregateId(payment.getPaymentId())
                .eventType("PAYMENT_REQUESTED")
                .topic("payment-requested")
                .payload(payload)
                .status("NEW")
                .retryCount(0)
                .build();

        try {
            outboxEventRepository.saveAndFlush(outboxEvent);

        } catch (DataIntegrityViolationException ex) {
            // Prevent duplicate Outbox event creation.
            throw new IllegalStateException(
                    "Duplicate Outbox event for payment: "
                            + payment.getPaymentId(), ex);
        }

        log.info(
                "Payment and Outbox event saved successfully. "
                        + "PaymentId={}, OrderId={}, EventId={}",
                payment.getPaymentId(),
                payment.getOrderId(),
                eventId
        );

        // Step 8: Return response. OutboxPublisher publishes asynchronously.
        return mapToResponse(payment);
    }

    /**
     * Retrieves payment details using payment ID.
     */
    @Override
    public PaymentResponse getPayment(Long paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found: " + paymentId));

        return mapToResponse(payment);
    }

    /**
     * Retrieves payment details using order ID.
     */
    @Override
    public PaymentResponse getPaymentByOrderId(Long orderId) {

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found for order: " + orderId));

        return mapToResponse(payment);
    }

    /**
     * Retrieves payment history for a member.
     */
    @Override
    public List<PaymentResponse> getPaymentsByMemberId(Long memberId) {

        return paymentRepository.findByMemberId(memberId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /**
     * Converts Payment entity into PaymentResponse DTO.
     */
    private PaymentResponse mapToResponse(Payment payment) {

        return PaymentResponse.builder()
                .paymentId(payment.getPaymentId())
                .orderId(payment.getOrderId())
                .memberId(payment.getMemberId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .transactionReference(payment.getTransactionReference())
                .failureReason(payment.getFailureReason())
                .paymentInitiatedAt(payment.getPaymentInitiatedAt())
                .paymentCompletedAt(payment.getPaymentCompletedAt())
                .paymentFailedAt(payment.getPaymentFailedAt())
                .build();
    }
}