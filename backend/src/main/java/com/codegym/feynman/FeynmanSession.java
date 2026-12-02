package com.codegym.feynman;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Sessione del metodo Feynman su un argomento: raccoglie i tentativi di spiegazione. */
@Entity
@Table(name = "feynman_session")
public class FeynmanSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeynmanStatus status = FeynmanStatus.ACTIVE;

    @Column(name = "best_score")
    private Integer bestScore;

    @Column(name = "passed_at")
    private Instant passedAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected FeynmanSession() {
    }

    public FeynmanSession(Long topicId) {
        this.topicId = topicId;
    }

    public Long getId() { return id; }
    public Long getTopicId() { return topicId; }
    public FeynmanStatus getStatus() { return status; }
    public void setStatus(FeynmanStatus status) { this.status = status; }
    public Integer getBestScore() { return bestScore; }
    public void setBestScore(Integer bestScore) { this.bestScore = bestScore; }
    public Instant getPassedAt() { return passedAt; }
    public void setPassedAt(Instant passedAt) { this.passedAt = passedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
