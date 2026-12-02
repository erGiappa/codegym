package com.codegym.feynman;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Una spiegazione inviata in una sessione, con la valutazione ricevuta (JSON serializzato). */
@Entity
@Table(name = "feynman_attempt")
public class FeynmanAttempt {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "session_id", nullable = false)
    private Long sessionId;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private String explanation;

    @Column(nullable = false)
    private int score;

    @Column(nullable = false)
    private String evaluation;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected FeynmanAttempt() {
    }

    public FeynmanAttempt(Long sessionId, int sortOrder, String explanation, int score, String evaluation) {
        this.sessionId = sessionId;
        this.sortOrder = sortOrder;
        this.explanation = explanation;
        this.score = score;
        this.evaluation = evaluation;
    }

    public Long getId() { return id; }
    public Long getSessionId() { return sessionId; }
    public int getSortOrder() { return sortOrder; }
    public String getExplanation() { return explanation; }
    public int getScore() { return score; }
    public String getEvaluation() { return evaluation; }
    public Instant getCreatedAt() { return createdAt; }
}
