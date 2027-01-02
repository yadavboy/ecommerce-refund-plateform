package com.ecommerce.refund.service.impl;

import com.ecommerce.refund.client.OrderClient;
import com.ecommerce.refund.client.PaymentClient;
import com.ecommerce.refund.dto.event.RefundEvent;
import com.ecommerce.refund.dto.request.RefundRequest;
import com.ecommerce.refund.dto.response.OrderResponse;
import com.ecommerce.refund.dto.response.PaymentResponse;
import com.ecommerce.refund.dto.response.RefundResponse;
import com.ecommerce.refund.entity.OutboxEvent;
import com.ecommerce.refund.entity.Refund;
import com.ecommerce.refund.enums.RefundStatus;
import com.ecommerce.refund.enums.RefundType;
import com.ecommerce.refund.exception.ResourceNotFoundException;
import com.ecommerce.refund.repository.OutboxEventRepository;
import com.ecommerce.refund.repository.RefundBalanceLockRepository;
import com.ecommerce.refund.repository.RefundRepository;
import com.ecommerce.refund.service.RefundService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Service
public class RefundServiceImpl implements RefundService {

    private final RefundRepository refundRepository;
    private final RefundBalanceLockRepository balanceLockRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final OrderClient orderClient;
    private final PaymentClient paymentClient;
    private final ObjectMapper objectMapper;

    @Value("${refund.eligibility.allowed-order-statuses}")
    private List<String> eligibleOrderStatuses;

    public RefundServiceImpl(
            RefundRepository refundRepository,
            RefundBalanceLockRepository balanceLockRepository,
            OutboxEventRepository outboxEventRepository,
            OrderClient orderClient,
            PaymentClient paymentClient,
            ObjectMapper objectMapper) {

        this.refundRepository = refundRepository;
        this.balanceLockRepository = balanceLockRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.orderClient = orderClient;
        this.paymentClient = paymentClient;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public RefundResponse initiateRefund(RefundRequest request) {

        // 1. Validate idempotency key
        var existingRefund = refundRepository
                .findByIdempotencyKey(request.idempotencyKey());

        if (existingRefund.isPresent()) {

            Refund existing = existingRefund.get();

            boolean sameRequest =
                    Objects.equals(existing.getOrderId(), request.orderId())
                            && Objects.equals(existing.getPaymentId(), request.paymentId())
                            && Objects.equals(existing.getMemberId(), request.memberId())
                            && existing.getRefundAmount()
                            .compareTo(request.refundAmount()) == 0;

            if (!sameRequest) {
                throw new IllegalArgumentException(
                        "Idempotency key already used with different request details");
            }

            return mapToResponse(existing);
        }

        // 2. Validate request amount
        BigDecimal requestedAmount = request.refundAmount();

        if (requestedAmount == null
                || requestedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(
                    "Refund amount must be greater than zero");
        }

        // 3. Validate order
        OrderResponse order =
                orderClient.getOrderById(request.orderId());

        if (!Objects.equals(order.memberId(), request.memberId())) {
            throw new IllegalArgumentException(
                    "Order does not belong to requested member");
        }

        if (eligibleOrderStatuses.stream()
                .noneMatch(status -> status.equalsIgnoreCase(order.status()))) {

            throw new IllegalArgumentException(
                    "Order is not eligible for refund. Current status: "
                            + order.status());
        }

        // 4. Validate payment
        PaymentResponse payment =
                paymentClient.getPaymentById(request.paymentId());

        if (!Objects.equals(payment.orderId(), request.orderId())) {
            throw new IllegalArgumentException(
                    "Payment does not belong to requested order");
        }

        if (!Objects.equals(payment.memberId(), request.memberId())) {
            throw new IllegalArgumentException(
                    "Payment does not belong to requested member");
        }

        if (!"SUCCESS".equalsIgnoreCase(payment.status())) {
            throw new IllegalArgumentException(
                    "Only successful payments can be refunded");
        }

        // 5. Acquire payment-level database lock.
        // The lock is held until this transaction commits or rolls back.
        balanceLockRepository.createLockIfNotExists(request.paymentId());

        balanceLockRepository.lockPayment(request.paymentId());

        // 6. Recheck idempotency after acquiring lock.
        // This protects against simultaneous requests using the same key.
        existingRefund = refundRepository
                .findByIdempotencyKey(request.idempotencyKey());

        if (existingRefund.isPresent()) {

            Refund existing = existingRefund.get();

            boolean sameRequest =
                    Objects.equals(existing.getOrderId(), request.orderId())
                            && Objects.equals(existing.getPaymentId(), request.paymentId())
                            && Objects.equals(existing.getMemberId(), request.memberId())
                            && existing.getRefundAmount()
                            .compareTo(requestedAmount) == 0;

            if (!sameRequest) {
                throw new IllegalArgumentException(
                        "Idempotency key already used with different request details");
            }

            return mapToResponse(existing);
        }

        // 7. Calculate already refunded amount.
        BigDecimal alreadyRefunded = refundRepository
                .findByPaymentId(request.paymentId())
                .stream()
                .filter(refund ->
                        refund.getRefundStatus() == RefundStatus.COMPLETED
                                || refund.getRefundStatus() == RefundStatus.PENDING
                                || refund.getRefundStatus() == RefundStatus.PROCESSING)
                .map(Refund::getRefundAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // 8. Use the lower of order total and successful payment amount.
        BigDecimal refundableBase =
                order.totalAmount().min(payment.amount());

        BigDecimal refundableAmount =
                refundableBase.subtract(alreadyRefunded);

        if (refundableAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalStateException(
                    "Existing refunds exceed the refundable amount");
        }

        if (requestedAmount.compareTo(refundableAmount) > 0) {
            throw new IllegalArgumentException(
                    "Refund amount exceeds refundable balance: "
                            + refundableAmount);
        }

        // 9. Create refund
        Refund refund = new Refund();

        refund.setOrderId(request.orderId());
        refund.setPaymentId(request.paymentId());
        refund.setMemberId(request.memberId());
        refund.setRefundAmount(requestedAmount);

        refund.setRefundType(
                requestedAmount.compareTo(refundableAmount) == 0
                        ? RefundType.FULL
                        : RefundType.PARTIAL);

        refund.setRefundStatus(RefundStatus.PENDING);
        refund.setReason(request.reason());
        refund.setIdempotencyKey(request.idempotencyKey());
        refund.setRefundInitiatedAt(Instant.now());

        Refund savedRefund = refundRepository.saveAndFlush(refund);

        // 10. Create outbox event
        RefundEvent refundEvent = new RefundEvent(
                UUID.randomUUID().toString(),
                "REFUND_REQUESTED",
                savedRefund.getId(),
                savedRefund.getOrderId(),
                savedRefund.getPaymentId(),
                savedRefund.getMemberId(),
                savedRefund.getRefundAmount(),
                Instant.now()
        );

        OutboxEvent outboxEvent = new OutboxEvent();

        outboxEvent.setAggregateId(savedRefund.getId());
        outboxEvent.setEventType("REFUND_REQUESTED");
        outboxEvent.setTopic("refund-requested");
        outboxEvent.setPayload(toJson(refundEvent));

        outboxEventRepository.save(outboxEvent);

        return mapToResponse(savedRefund);
    }

    @Override
    @Transactional(readOnly = true)
    public RefundResponse getRefundById(Long refundId) {

        Refund refund = refundRepository.findById(refundId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Refund not found: " + refundId));

        return mapToResponse(refund);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RefundResponse> getRefundsByOrderId(Long orderId) {

        return refundRepository
                .findByOrderIdOrderByCreatedAtDesc(orderId)
                .stream()
                .map(this::mapToResponse)
                .toList();
    }

    private RefundResponse mapToResponse(Refund refund) {

        return new RefundResponse(
                refund.getId(),
                refund.getOrderId(),
                refund.getPaymentId(),
                refund.getMemberId(),
                refund.getRefundAmount(),
                refund.getRefundType(),
                refund.getRefundStatus(),
                refund.getReason(),
                refund.getRefundInitiatedAt(),
                refund.getRefundCompletedAt(),
                refund.getCreatedAt(),
                refund.getUpdatedAt()
        );
    }

    private String toJson(RefundEvent event) {

        try {
            return objectMapper.writeValueAsString(event);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Unable to serialize refund event",
                    exception);
        }
    }
}