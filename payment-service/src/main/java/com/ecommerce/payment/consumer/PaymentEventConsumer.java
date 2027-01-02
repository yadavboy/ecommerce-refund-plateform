
package com.ecommerce.payment.consumer;

import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.entity.OutboxEvent;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.entity.ProcessedEvent;
import com.ecommerce.payment.enums.PaymentStatus;
import com.ecommerce.payment.repository.OutboxEventRepository;
import com.ecommerce.payment.repository.PaymentRepository;
import com.ecommerce.payment.repository.ProcessedEventRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * Consumes payment requests and processes them idempotently.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final PaymentRepository paymentRepository;
    private final ProcessedEventRepository processedEventRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final ObjectMapper objectMapper;

    @Value("${payment.gateway.failure-threshold}")
    private BigDecimal paymentFailureThreshold;

    /**
     * Consumes payment requests and prevents duplicate event processing.
     */
    @KafkaListener(
            topics = "${app.kafka.topics.payment-requested}",
            groupId = "payment-processor-group"
    )
    @Transactional
    public void processPayment(PaymentEvent event) {

        log.info(
                "Received payment request. EventId={}, PaymentId={}",
                event.getEventId(),
                event.getPaymentId()
        );

        // Step 1: Validate event identity.
        if (event.getEventId() == null || event.getEventId().isBlank()) {
            throw new IllegalArgumentException(
                    "Payment event must contain a valid eventId"
            );
        }

        // Step 2: Check whether the event was already processed.
        if (processedEventRepository.existsByEventId(event.getEventId())) {

            log.info(
                    "Duplicate payment event ignored. EventId={}",
                    event.getEventId()
            );

            return;
        }

        // Step 3: Retrieve payment.
        Payment payment = paymentRepository.findById(event.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + event.getPaymentId()
                ));

        // Step 4: Additional protection against already completed payments.
        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED) {

            log.info(
                    "Payment already completed. PaymentId={}, Status={}",
                    payment.getPaymentId(),
                    payment.getStatus()
            );

            saveProcessedEvent(event);
            return;
        }

        // Step 5: Simulate payment gateway response.
        Instant paymentResultTime = Instant.now();

        log.info(
                "Gateway check: paymentAmount={}, failureThreshold={}",
                payment.getAmount(),
                paymentFailureThreshold
        );

        if (payment.getAmount().compareTo(paymentFailureThreshold) >= 0) {

            // Amount >= configured threshold: Payment FAILED.
            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(
                    "Payment rejected by simulated gateway"
            );

            payment.setPaymentFailedAt(paymentResultTime);
            payment.setPaymentCompletedAt(null);

        } else {

            // Amount < configured threshold: Payment SUCCESS.
            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionReference(
                    "TXN-" + UUID.randomUUID()
            );
            payment.setFailureReason(null);

            payment.setPaymentCompletedAt(paymentResultTime);
            payment.setPaymentFailedAt(null);
        }

        paymentRepository.save(payment);

        // Step 6: Save processed event ID.
        saveProcessedEvent(event);

        // Step 7: Create payment result event in Outbox.
        savePaymentResultOutboxEvent(payment, paymentResultTime);

        log.info(
                "Payment processed successfully. PaymentId={}, Status={}, EventId={}",
                payment.getPaymentId(),
                payment.getStatus(),
                event.getEventId()
        );
    }

    /**
     * Persists the successfully processed event identifier.
     */
    private void saveProcessedEvent(PaymentEvent event) {

        ProcessedEvent processedEvent = ProcessedEvent.builder()
                .eventId(event.getEventId())
                .eventType("PAYMENT_REQUESTED")
                .aggregateId(event.getPaymentId())
                .processedAt(Instant.now())
                .build();

        processedEventRepository.save(processedEvent);
    }

    /**
     * Creates an Outbox record for the final payment result.
     */
    private void savePaymentResultOutboxEvent(
            Payment payment,
            Instant paymentResultTime) {

        boolean successful =
                payment.getStatus() == PaymentStatus.SUCCESS;

        String eventType = successful
                ? "PAYMENT_COMPLETED"
                : "PAYMENT_FAILED";

        String topic = successful
                ? "payment-completed"
                : "payment-failed";

        PaymentEvent resultEvent = PaymentEvent.builder()
                .eventId(UUID.randomUUID().toString())
                .paymentId(payment.getPaymentId())
                .orderId(payment.getOrderId())
                .memberId(payment.getMemberId())
                .amount(payment.getAmount())
                .paymentMethod(payment.getPaymentMethod())
                .status(payment.getStatus())
                .failureReason(payment.getFailureReason())
                .eventTime(paymentResultTime)
                .build();

        String payload;

        try {
            payload = objectMapper.writeValueAsString(resultEvent);

        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Unable to serialize payment result event",
                    ex
            );
        }

        OutboxEvent outboxEvent = OutboxEvent.builder()
                .eventId(resultEvent.getEventId())
                .aggregateType("PAYMENT")
                .aggregateId(payment.getPaymentId())
                .eventType(eventType)
                .topic(topic)
                .payload(payload)
                .status("NEW")
                .retryCount(0)
                .build();

        outboxEventRepository.save(outboxEvent);
    }
}