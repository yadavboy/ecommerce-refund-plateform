package com.ecommerce.payment.consumer;

import com.ecommerce.payment.dto.PaymentEvent;
import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.enums.PaymentStatus;
import com.ecommerce.payment.producer.PaymentEventProducer;
import com.ecommerce.payment.repository.PaymentRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final PaymentRepository paymentRepository;
    private final PaymentEventProducer paymentEventProducer;

    private static final BigDecimal PAYMENT_LIMIT =
            new BigDecimal("100000");

    /** Consumes payment requests and processes the payment. */
    @KafkaListener(
            topics = "${app.kafka.topics.payment-requested}",
            groupId = "payment-processor-group"
    )
    public void processPayment(PaymentEvent event) {

        log.info("Received payment request: {}", event.getPaymentId());

        Payment payment = paymentRepository.findById(event.getPaymentId())
                .orElseThrow(() -> new IllegalStateException(
                        "Payment not found: " + event.getPaymentId()));

        // Ignore duplicate deliveries after a terminal result.
        if (payment.getStatus() == PaymentStatus.SUCCESS
                || payment.getStatus() == PaymentStatus.FAILED) {

            log.info("Payment already processed: {}", payment.getPaymentId());
            return;
        }

        payment.setStatus(PaymentStatus.PROCESSING);
        paymentRepository.saveAndFlush(payment);

        // Simulate payment gateway response.
        if (payment.getAmount().compareTo(PAYMENT_LIMIT) < 0) {

            payment.setStatus(PaymentStatus.SUCCESS);
            payment.setTransactionReference(
                    "TXN-" + UUID.randomUUID());

            payment.setFailureReason(null);

        } else {

            payment.setStatus(PaymentStatus.FAILED);
            payment.setFailureReason(
                    "Payment rejected by simulated gateway");
        }

        Payment updatedPayment = paymentRepository.saveAndFlush(payment);

        PaymentEvent resultEvent = PaymentEvent.builder()
                .paymentId(updatedPayment.getPaymentId())
                .orderId(updatedPayment.getOrderId())
                .memberId(updatedPayment.getMemberId())
                .amount(updatedPayment.getAmount())
                .paymentMethod(updatedPayment.getPaymentMethod())
                .status(updatedPayment.getStatus())
                .failureReason(updatedPayment.getFailureReason())
                .eventTime(java.time.LocalDateTime.now())
                .build();

        // Publish the final payment result.
        if (updatedPayment.getStatus() == PaymentStatus.SUCCESS) {
            paymentEventProducer.publishPaymentCompleted(resultEvent);
        } else {
            paymentEventProducer.publishPaymentFailed(resultEvent);
        }

        log.info(
                "Payment processed. PaymentId={}, Status={}",
                updatedPayment.getPaymentId(),
                updatedPayment.getStatus()
        );
    }
}