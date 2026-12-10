package com.codegym.proposal;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Proposta del coach in attesa di approvazione. Il payload è la richiesta da eseguire, in JSON. */
@Entity
@Table(name = "ai_proposal")
public class AiProposal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProposalKind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ProposalStatus status = ProposalStatus.PENDING;

    @Column(name = "topic_id", nullable = false)
    private Long topicId;

    @Column(name = "target_id")
    private Long targetId;

    @Column(name = "base_version")
    private Long baseVersion;

    @Column(nullable = false, length = 200)
    private String label;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    protected AiProposal() {
    }

    public AiProposal(ProposalKind kind, Long topicId, Long targetId, Long baseVersion, String label,
                      String reason, String payload) {
        this.kind = kind;
        this.topicId = topicId;
        this.targetId = targetId;
        this.baseVersion = baseVersion;
        this.label = label;
        this.reason = reason;
        this.payload = payload;
    }

    public void decide(ProposalStatus decision) {
        this.status = decision;
        this.decidedAt = Instant.now();
    }

    public Long getId() { return id; }
    public ProposalKind getKind() { return kind; }
    public ProposalStatus getStatus() { return status; }
    public Long getTopicId() { return topicId; }
    public Long getTargetId() { return targetId; }
    public Long getBaseVersion() { return baseVersion; }
    public String getLabel() { return label; }
    public String getReason() { return reason; }
    public String getPayload() { return payload; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getDecidedAt() { return decidedAt; }
}
