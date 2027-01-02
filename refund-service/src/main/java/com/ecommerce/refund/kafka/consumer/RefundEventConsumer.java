package com.ecommerce.refund.kafka.consumer;

import com.ecommerce.refund.dto.event.RefundEvent;
import com.ecommerce.refund.service.RefundProcessingService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.DltHandler;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.annotation.RetryableTopic;
import org.springframework.retry.annotation.Backoff;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
public class RefundEventConsumer {

    private static final Logger log =
            LoggerFactory.getLogger(RefundEventConsumer.class);

    private final RefundProcessingService refundProcessingService;
    private final ObjectMapper objectMapper;

    public RefundEventConsumer(
            RefundProcessingService refundProcessingService,
            ObjectMapper objectMapper) {

        this.refundProcessingService = refundProcessingService;
        this.objectMapper = objectMapper;
    }

    @RetryableTopic(
            attempts = "3",
            backoff = @Backoff(
                    delay = 2000,
                    multiplier = 2.0
            ),
            dltTopicSuffix = ".DLT"
    )
    @KafkaListener(
            topics = "refund-requested",
            groupId = "refund-service-group"
    )
    public void consumeRefundRequested(String payload) {

        try {
            RefundEvent event = objectMapper.readValue(
                    payload,
                    RefundEvent.class
            );

            log.info(
                    "Received refund request. EventId: {}, RefundId: {}",
                    event.eventId(),
                    event.refundId()
            );

            refundProcessingService.processRefund(event);

        } catch (Exception exception) {

            log.error("Refund event processing failed", exception);

            throw new IllegalStateException(
                    "Unable to process refund event",
                    exception
            );
        }
    }

    @DltHandler
    public void handleDlt(
            String payload,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic) {

        log.error(
                "Refund event moved to DLT. Topic: {}, Payload: {}",
                topic,
                payload
        );
    }
}
