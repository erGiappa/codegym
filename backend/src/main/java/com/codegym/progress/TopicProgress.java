package com.codegym.progress;

import java.time.Instant;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Avanzamento di un argomento. La chiave è l'id dell'argomento (un solo utente). */
@Entity
@Table(name = "topic_progress")
public class TopicProgress {

    @Id
    @Column(name = "topic_id")
    private Long topicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TopicStatus status = TopicStatus.NOT_STARTED;

    @Column(name = "studied_at")
    private Instant studiedAt;

    /** Conferma esplicita dell'admin (proposta approvata): lo stato resta MASTERED anche senza le regole. */
    @Column(name = "mastered_confirmed", nullable = false)
    private boolean masteredConfirmed;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected TopicProgress() {
    }

    public TopicProgress(Long topicId) {
        this.topicId = topicId;
    }

    public Long getTopicId() { return topicId; }
    public TopicStatus getStatus() { return status; }
    public void setStatus(TopicStatus status) { this.status = status; }
    public Instant getStudiedAt() { return studiedAt; }
    public void setStudiedAt(Instant studiedAt) { this.studiedAt = studiedAt; }
    public boolean isMasteredConfirmed() { return masteredConfirmed; }
    public void setMasteredConfirmed(boolean masteredConfirmed) { this.masteredConfirmed = masteredConfirmed; }
    public Instant getUpdatedAt() { return updatedAt; }
}
