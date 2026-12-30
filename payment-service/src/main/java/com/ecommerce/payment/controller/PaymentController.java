package com.ecommerce.payment.controller;

import com.ecommerce.payment.dto.PaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;
import com.ecommerce.payment.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /** Initiates a payment request. */
    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PaymentResponse initiatePayment(
            @Valid @RequestBody PaymentRequest request) {
        return paymentService.initiatePayment(request);
    }

    /** Retrieves payment using payment ID. */
    @GetMapping("/{paymentId}")
    public PaymentResponse getPayment(
            @PathVariable("paymentId") Long paymentId) {
        return paymentService.getPayment(paymentId);
    }

    /** Retrieves payment using order ID. */
    @GetMapping("/order/{orderId}")
    public PaymentResponse getPaymentByOrderId(
            @PathVariable("orderId") Long orderId) {
        return paymentService.getPaymentByOrderId(orderId);
    }

    /** Retrieves all payments made by a member. */
    @GetMapping("/member/{memberId}")
    public List<PaymentResponse> getPaymentsByMemberId(
            @PathVariable("memberId") Long memberId) {
        return paymentService.getPaymentsByMemberId(memberId);
    }
}