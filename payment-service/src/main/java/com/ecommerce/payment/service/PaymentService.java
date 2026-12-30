package com.ecommerce.payment.service;

import com.ecommerce.payment.dto.PaymentRequest;
import com.ecommerce.payment.dto.PaymentResponse;

import java.util.List;

public interface PaymentService {

    /** Initiates payment for an existing order. */
    PaymentResponse initiatePayment(PaymentRequest request);

    /** Retrieves payment details using payment ID. */
    PaymentResponse getPayment(Long paymentId);

    /** Retrieves payment details using order ID. */
    PaymentResponse getPaymentByOrderId(Long orderId);

    /** Retrieves payment history for a member. */
    List<PaymentResponse> getPaymentsByMemberId(Long memberId);
}