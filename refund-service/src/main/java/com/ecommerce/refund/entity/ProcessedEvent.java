package com.ecommerce.refund.entity;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "refund_processed_events",
       uniqueConstraints = @UniqueConstraint(
           name = "uk_refund_processed_event",
           columnNames = "event_id"
       ))
public class ProcessedEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, length = 150)
    private String eventId;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public Long getId() { return id; }
    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public Instant getProcessedAt() { return processedAt; }
    public void setProcessedAt(Instant processedAt) { this.processedAt = processedAt; }
}
