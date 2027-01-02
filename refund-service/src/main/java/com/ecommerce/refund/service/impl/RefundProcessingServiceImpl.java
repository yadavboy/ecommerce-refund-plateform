package com.ecommerce.refund.service.impl;

import com.ecommerce.refund.dto.event.RefundEvent;
import com.ecommerce.refund.entity.OutboxEvent;
import com.ecommerce.refund.entity.ProcessedEvent;
import com.ecommerce.refund.entity.Refund;
import com.ecommerce.refund.enums.RefundStatus;
import com.ecommerce.refund.exception.ResourceNotFoundException;
import com.ecommerce.refund.gateway.RefundGateway;
import com.ecommerce.refund.repository.OutboxEventRepository;
import com.ecommerce.refund.repository.ProcessedEventRepository;
import com.ecommerce.refund.repository.RefundRepository;
import com.ecommerce.refund.service.RefundProcessingService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

@Service
public class RefundProcessingServiceImpl
        implements RefundProcessingService {

    private final RefundRepository refundRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final RefundGateway refundGateway;
    private final ObjectMapper objectMapper;

    public RefundProcessingServiceImpl(
            RefundRepository refundRepository,
            ProcessedEventRepository processedEventRepository,
            OutboxEventRepository outboxEventRepository,
            RefundGateway refundGateway,
            ObjectMapper objectMapper) {

        this.refundRepository = refundRepository;
        this.processedEventRepository = processedEventRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.refundGateway = refundGateway;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public void processRefund(RefundEvent refundEvent) {

        // 1. Idempotency check
        if (processedEventRepository.existsByEventId(
                refundEvent.eventId())) {

            return;
        }

        // 2. Find refund
        Refund refund = refundRepository.findById(
                        refundEvent.refundId())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Refund not found: "
                                        + refundEvent.refundId()));

        // 3. Prevent processing an already completed refund
        if (refund.getRefundStatus() == RefundStatus.COMPLETED
                || refund.getRefundStatus() == RefundStatus.FAILED) {

            saveProcessedEvent(refundEvent.eventId());
            return;
        }

        // 4. Update status to PROCESSING
        refund.setRefundStatus(RefundStatus.PROCESSING);
        refundRepository.save(refund);

        // 5. Call simulated refund gateway
        boolean success = refundGateway.processRefund(refundEvent);

        Instant now = Instant.now();

        if (success) {

            // 6A. Refund successful
            refund.setRefundStatus(RefundStatus.COMPLETED);
            refund.setRefundCompletedAt(now);
            refund.setFailureReason(null);

            refundRepository.save(refund);

            // Create completion event in Outbox
            createOutboxEvent(
                    refund,
                    "REFUND_COMPLETED",
                    "refund-completed",
                    now
            );

        } else {

            // 6B. Refund failed
            refund.setRefundStatus(RefundStatus.FAILED);
            refund.setFailureReason(
                    "Simulated payment gateway failure"
            );

            refundRepository.save(refund);

            // Create failure event in Outbox
            createOutboxEvent(
                    refund,
                    "REFUND_FAILED",
                    "refund-failed",
                    now
            );
        }

        // 7. Record processed event
        saveProcessedEvent(refundEvent.eventId());
    }

    private void saveProcessedEvent(String eventId) {

        ProcessedEvent processedEvent = new ProcessedEvent();

        processedEvent.setEventId(eventId);
        processedEvent.setProcessedAt(Instant.now());

        processedEventRepository.save(processedEvent);
    }

    private void createOutboxEvent(
            Refund refund,
            String eventType,
            String topic,
            Instant occurredAt) {

        RefundEvent event = new RefundEvent(
                UUID.randomUUID().toString(),
                eventType,
                refund.getId(),
                refund.getOrderId(),
                refund.getPaymentId(),
                refund.getMemberId(),
                refund.getRefundAmount(),
                occurredAt
        );

        OutboxEvent outboxEvent = new OutboxEvent();

        outboxEvent.setAggregateId(refund.getId());
        outboxEvent.setEventType(eventType);
        outboxEvent.setTopic(topic);
        outboxEvent.setPayload(toJson(event));

        outboxEventRepository.save(outboxEvent);
    }

    private String toJson(RefundEvent event) {

        try {
            return objectMapper.writeValueAsString(event);

        } catch (JsonProcessingException exception) {

            throw new IllegalStateException(
                    "Unable to serialize refund event",
                    exception
            );
        }
    }
}
