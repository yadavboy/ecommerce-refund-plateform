package com.ecommerce.payment.service.impl;

import com.ecommerce.payment.client.OrderServiceClient;
import com.ecommerce.payment.dto.OrderClientResponse;
import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.dto.PaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.enums.OrderStatus;
import com.ecommerce.payment.enums.PaymentStatus;
import com.ecommerce.payment.exception.DuplicatePaymentException;
import com.ecommerce.payment.exception.InvalidPaymentException;
import com.ecommerce.payment.exception.PaymentNotFoundException;
import com.ecommerce.payment.producer.PaymentEventProducer;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.service.PaymentService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import com.ecommerce.payment.entity.OutboxEvent;
import com.ecommerce.payment.repository.OutboxEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderServiceClient orderServiceClient;
    private final PaymentEventProducer paymentEventProducer;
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

        payment = paymentRepository.saveAndFlush(payment);

        // Step 4: Build payment event.
        PaymentEvent event = PaymentEvent.builder()
                .paymentId(payment.getPaymentId())
                .orderId(payment.getOrderId())
                .memberId(payment.getMemberId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(PaymentStatus.PENDING)
                .eventTime(LocalDateTime.now())
                .build();

        // Step 5: Serialize event into JSON.
        String payload;

        try {
            payload = objectMapper.writeValueAsString(event);

        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Unable to serialize payment event", ex);
        }

        // Step 6: Save event in Outbox table.
        OutboxEvent outboxEvent = OutboxEvent.builder()
                .aggregateType("PAYMENT")
                .aggregateId(payment.getPaymentId())
                .eventType("PAYMENT_REQUESTED")
                .topic("payment-requested")
                .payload(payload)
                .status("NEW")
                .retryCount(0)
                .build();

        outboxEventRepository.save(outboxEvent);

        log.info(
                "Payment and Outbox event saved successfully. PaymentId={}, OrderId={}",
                payment.getPaymentId(),
                payment.getOrderId()
        );

        // Step 7: Return response. Kafka publishing happens asynchronously.
        return mapToResponse(payment);
    }

    /** Retrieves payment details using payment ID. */
    @Override
    public PaymentResponse getPayment(Long paymentId) {

        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found: " + paymentId));

        return mapToResponse(payment);
    }

    /** Retrieves payment details using order ID. */
    @Override
    public PaymentResponse getPaymentByOrderId(Long orderId) {

        Payment payment = paymentRepository.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException(
                        "Payment not found for order: " + orderId));

        return mapToResponse(payment);
    }

    /** Retrieves payment history for a member. */
    @Override
    public List<PaymentResponse> getPaymentsByMemberId(Long memberId) {

        return paymentRepository.findByMemberId(memberId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    /** Converts Payment entity into PaymentResponse DTO. */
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
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}