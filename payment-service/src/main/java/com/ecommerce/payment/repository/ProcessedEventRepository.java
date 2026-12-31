package com.ecommerce.payment.repository;

import com.ecommerce.payment.entity.ProcessedEvent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedEventRepository
        extends JpaRepository<ProcessedEvent, Long> {

    /**
     * Checks whether a Kafka event has already been processed.
     */
    boolean existsByEventId(String eventId);
}