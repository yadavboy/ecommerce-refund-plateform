package com.ecommerce.payment.service;

import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.entity.OutboxEvent;
import com.ecommerce.payment.repository.OutboxEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Component
@RequiredArgsConstructor
@Slf4j
public class OutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.outbox.retry-delay:5000}")
    private long retryDelay;

    /**
     * Periodically retrieves unpublished events and sends them to Kafka.
     */
    @Scheduled(fixedDelayString = "${app.outbox.retry-delay:5000}")
    public void publishPendingEvents() {

        List<OutboxEvent> events =
                outboxEventRepository
                        .findTop50ByStatusOrderByCreatedAtAsc("NEW");

        for (OutboxEvent outboxEvent : events) {
            publishEvent(outboxEvent);
        }
    }

    /**
     * Publishes an individual Outbox event and updates its status.
     */
    private void publishEvent(OutboxEvent outboxEvent) {

        try {
            PaymentEvent event = objectMapper.readValue(
                    outboxEvent.getPayload(),
                    PaymentEvent.class
            );

            kafkaTemplate.send(
                    outboxEvent.getTopic(),
                    String.valueOf(event.getPaymentId()),
                    event
            ).get(10, TimeUnit.SECONDS);

            // Mark event as published only after broker acknowledgement.
            outboxEvent.setStatus("PUBLISHED");
            outboxEvent.setPublishedAt(LocalDateTime.now());
            outboxEvent.setLastError(null);

            outboxEventRepository.save(outboxEvent);

            log.info(
                    "Outbox event published successfully. OutboxId={}, PaymentId={}",
                    outboxEvent.getId(),
                    event.getPaymentId()
            );

        } catch (Exception ex) {

            outboxEvent.setRetryCount(
                    outboxEvent.getRetryCount() + 1
            );

            outboxEvent.setLastError(
                    ex.getMessage() != null
                            ? ex.getMessage()
                            : ex.getClass().getSimpleName()
            );

            outboxEventRepository.save(outboxEvent);

            log.error(
                    "Outbox publishing failed. OutboxId={}, RetryCount={}",
                    outboxEvent.getId(),
                    outboxEvent.getRetryCount(),
                    ex
            );
        }
    }
}