package com.ecommerce.payment.repository;

import com.ecommerce.payment.entity.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides database operations for pending Kafka events.
 */
public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, Long> {

    /**
     * Retrieves unpublished events in creation order.
     */
    List<OutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(String status);
}