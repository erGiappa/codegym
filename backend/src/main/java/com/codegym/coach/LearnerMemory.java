package com.codegym.coach;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Nota di memoria a lungo termine scritta dal coach su come studia l'apprendente. */
@Entity
@Table(name = "learner_memory")
public class LearnerMemory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Argomento a cui si riferisce la nota; {@code null} per le note generali. */
    @Column(name = "topic_id")
    private Long topicId;

    @Column(nullable = false, length = 500)
    private String note;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected LearnerMemory() {
    }

    public LearnerMemory(Long topicId, String note) {
        this.topicId = topicId;
        this.note = note;
    }

    public Long getId() { return id; }
    public Long getTopicId() { return topicId; }
    public String getNote() { return note; }
    public Instant getCreatedAt() { return createdAt; }
}
