package com.ecommerce.payment.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

/**
 * Stores events that must be reliably published to Kafka.
 * Events are in NEW state in DB unless published.
 */
@Entity
@Table(
        name = "outbox_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_outbox_event_id",
                        columnNames = "event_id"
                ),
                @UniqueConstraint(
                        name = "uk_outbox_aggregate_event",
                        columnNames = {"aggregate_id", "event_type"}
                )
        }
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OutboxEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 36)
    private String eventId;

    @Column(nullable = false, length = 50)
    private String aggregateType;

    @Column(nullable = false)
    private Long aggregateId;

    @Column(nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, length = 100)
    private String topic;

    @Column(nullable = false, columnDefinition = "JSON")
    private String payload;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(nullable = false)
    private Integer retryCount;

    @Column(length = 1000)
    private String lastError;

    // Records when the event was saved in the Outbox.
    @Column(nullable = false, updatable = false, columnDefinition = "TIMESTAMP(6)")
    private Instant eventCreatedAt;

    // Records the most recent Kafka publishing attempt.
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant lastAttemptAt;

    // Records when Kafka acknowledged successful publishing.
    @Column(columnDefinition = "TIMESTAMP(6)")
    private Instant publishedAt;

    /**
     * Initializes default Outbox values before persistence.
     */
    @PrePersist
    public void prePersist() {

        this.eventCreatedAt = Instant.now();

        if (this.status == null) {
            this.status = "NEW";
        }

        if (this.retryCount == null) {
            this.retryCount = 0;
        }
    }
}