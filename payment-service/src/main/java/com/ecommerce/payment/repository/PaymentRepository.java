package com.ecommerce.payment.repository;

import com.ecommerce.payment.entity.Payment;
import com.ecommerce.payment.enums.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    /** Finds payment details using order ID. */
    Optional<Payment> findByOrderId(Long orderId);

    /** Checks whether a payment already exists for an order. */
    boolean existsByOrderId(Long orderId);

    /** Retrieves payments by their current status. */
    List<Payment> findByStatus(PaymentStatus status);

    /** Retrieves payment history for a member. */
    List<Payment> findByMemberId(Long memberId);
}