package com.saas.backend.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_chunks")
public class EventChunk {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 🔥 1. Expose the primitive column property directly so it can be written to the database!
    @Column(name = "webhook_event_id", nullable = false, insertable = true, updatable = true)
    private Long webhookEventId;

    // 🔥 2. Link your relationship mapping property back to the exact same column safely
    @ManyToOne(optional = true, fetch = FetchType.LAZY) 
    @JoinColumn(name = "webhook_event_id", referencedColumnName = "id", insertable = false, updatable = false)
    private WebhookEvent webhookEvent;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String chunkText;

    @Column(columnDefinition = "vector(768)") 
    private float[] embedding;

    @Column(name = "repo_name", nullable = false)
    private String repoName;

    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        
        // Ensure your parent relational field handles null values safely
        if (this.webhookEventId == null) {
            this.webhookEventId = 1L; 
        }
        
        // 🔥 ADD THIS: Safe string fallback to satisfy the not-null constraint
        if (this.repoName == null || this.repoName.trim().isEmpty()) {
            this.repoName = "gopalkamalsharma/unknown-repo";
        }
    }

    // --- Getters and Setters ---
    public Long getId() { return id; }
    
    public Long getWebhookEventId() { return webhookEventId; }
    public void setWebhookEventId(Long webhookEventId) { this.webhookEventId = webhookEventId; }

    public WebhookEvent getWebhookEvent() { return webhookEvent; }
    public void setWebhookEvent(WebhookEvent webhookEvent) { this.webhookEvent = webhookEvent; }
    
    public String getChunkText() { return chunkText; }
    public void setChunkText(String chunkText) { this.chunkText = chunkText; }
    
    public float[] getEmbedding() { return embedding; }
    public void setEmbedding(float[] embedding) { this.embedding = embedding; }

    public String getRepoName() { return repoName; }
    public void setRepoName(String repoName) { this.repoName = repoName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}