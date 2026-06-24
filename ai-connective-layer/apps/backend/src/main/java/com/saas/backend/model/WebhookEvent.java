package com.saas.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "webhook_events")
public class WebhookEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String eventSource; // e.g., "LINEAR", "GITHUB"

    @Column(nullable = false)
    private String eventAction; // e.g., "OPENED", "CLOSED"

    @Column(columnDefinition = "TEXT")
    private String payloadBody;

    private LocalDateTime ingestedAt;

    @PrePersist
    protected void onCreate() {
        this.ingestedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public String getEventSource() { return eventSource; }
    public void setEventSource(String eventSource) { this.eventSource = eventSource; }
    public String getEventAction() { return eventAction; }
    public void setEventAction(String eventAction) { this.eventAction = eventAction; }
    public String getPayloadBody() { return payloadBody; }
    public void setPayloadBody(String payloadBody) { this.payloadBody = payloadBody; }
    public LocalDateTime getIngestedAt() { return ingestedAt; }
}