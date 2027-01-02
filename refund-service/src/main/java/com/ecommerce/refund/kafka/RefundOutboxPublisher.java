package com.ecommerce.refund.kafka;

import com.ecommerce.refund.entity.OutboxEvent;
import com.ecommerce.refund.repository.OutboxEventRepository;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Component
public class RefundOutboxPublisher {

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public RefundOutboxPublisher(
            OutboxEventRepository outboxEventRepository,
            KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {

        var events = outboxEventRepository
                .findTop100ByPublishedFalseOrderByIdAsc();

        for (OutboxEvent event : events) {
            try {
                kafkaTemplate.send(
                        event.getTopic(),
                        String.valueOf(event.getAggregateId()),
                        event.getPayload()
                ).get(10, TimeUnit.SECONDS);

                markPublished(event.getId());

            } catch (Exception exception) {
                // Keep the event pending. The next scheduled run retries it.
            }
        }
    }

    @Transactional
    public void markPublished(Long eventId) {

        OutboxEvent event = outboxEventRepository.findById(eventId)
                .orElseThrow();

        event.setPublished(true);
        event.setPublishedAt(Instant.now());
        outboxEventRepository.save(event);
    }
}
