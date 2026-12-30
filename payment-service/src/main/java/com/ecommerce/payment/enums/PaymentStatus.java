package com.ecommerce.payment.enums;

/** Defines the lifecycle status of a payment. */
public enum PaymentStatus {
    PENDING,
    PROCESSING,
    SUCCESS,
    FAILED,
    REFUNDED,
    PARTIALLY_REFUNDED
}