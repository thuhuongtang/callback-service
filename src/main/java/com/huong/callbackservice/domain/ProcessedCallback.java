package com.huong.callbackservice.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "processed_callback")
public class ProcessedCallback {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "provider",nullable = false)
    private String provider;
    @Column(name = "event_id",nullable = false)
    private String eventId;
    @Column(name = "payment_id",nullable = false)
    private UUID paymentId;

    @Enumerated(EnumType.STRING)
    @Column(name = "status",nullable = false)
    private CallbackOutcome status;
    @Column(name = "created_at")
    private Instant createdAt;

    public ProcessedCallback(){// required by JPA
    }

    public ProcessedCallback(String provider, String eventId, UUID paymentId, CallbackOutcome status) {
        this.provider = provider;
        this.eventId = eventId;
        this.paymentId = paymentId;
        this.status = status;
        this.createdAt=Instant.now();
    }

    public String getProvider() {
        return provider;
    }

    public String getEventId() {
        return eventId;
    }

    public Long getId() {
        return id;
    }

    public UUID getPaymentId() {
        return paymentId;
    }

    public CallbackOutcome getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
