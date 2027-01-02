package com.ecommerce.refund.repository;

import com.ecommerce.refund.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    Optional<Refund> findByIdempotencyKey(String idempotencyKey);

    List<Refund> findByOrderIdOrderByCreatedAtDesc(Long orderId);

    List<Refund> findByPaymentId(Long paymentId);
}
