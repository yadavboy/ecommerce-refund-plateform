package com.ecommerce.refund.client;

import com.ecommerce.refund.dto.response.PaymentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(
        name = "payment-service",
        url = "${services.payment.url}"
)
public interface PaymentClient {

    @GetMapping("/api/payments/{paymentId}")
    PaymentResponse getPaymentById(
            @PathVariable("paymentId") Long paymentId
    );
}
