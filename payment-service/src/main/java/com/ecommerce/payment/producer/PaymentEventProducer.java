    package com.ecommerce.payment.producer;

    import com.ecommerce.payment.dto.PaymentEvent;

    import lombok.RequiredArgsConstructor;
    import lombok.extern.slf4j.Slf4j;

    import org.springframework.beans.factory.annotation.Value;
    import org.springframework.kafka.core.KafkaTemplate;
    import org.springframework.stereotype.Component;

    import java.util.concurrent.TimeUnit;

    @Component
    @RequiredArgsConstructor
    @Slf4j
    public class PaymentEventProducer {

        private final KafkaTemplate<String, PaymentEvent> kafkaTemplate;

        @Value("${app.kafka.topics.payment-requested}")
        private String paymentRequestedTopic;

        @Value("${app.kafka.topics.payment-completed}")
        private String paymentCompletedTopic;

        @Value("${app.kafka.topics.payment-failed}")
        private String paymentFailedTopic;

        /** Publishes a new payment request to Kafka. */
        public void publishPaymentRequested(PaymentEvent event) {
            publishEvent(paymentRequestedTopic, event);
        }

        /** Publishes a successful payment event to Kafka. */
        public void publishPaymentCompleted(PaymentEvent event) {
            publishEvent(paymentCompletedTopic, event);
        }

        /** Publishes a failed payment event to Kafka. */
        public void publishPaymentFailed(PaymentEvent event) {
            publishEvent(paymentFailedTopic, event);
        }

        /** Sends a payment event and waits for broker acknowledgement. */
        private void publishEvent(String topic, PaymentEvent event) {
            try {
                kafkaTemplate.send(
                        topic,
                        String.valueOf(event.getPaymentId()),
                        event
                ).get(10, TimeUnit.SECONDS);

                log.info(
                        "Payment event published. Topic={}, PaymentId={}",
                        topic,
                        event.getPaymentId()
                );

            } catch (Exception ex) {
                log.error(
                        "Failed to publish payment event. Topic={}, PaymentId={}",
                        topic,
                        event.getPaymentId(),
                        ex
                );

                throw new IllegalStateException(
                        "Unable to publish payment event to Kafka", ex);
            }
        }
    }