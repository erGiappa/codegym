package com.codegym.proposal;

import java.time.Instant;

import tools.jackson.databind.JsonNode;

/** Contratti dell'API delle proposte. */
public final class ProposalDtos {

    private ProposalDtos() {
    }

    /** Proposta come la vede l'admin: il payload è il contenuto proposto, così com'è stato salvato. */
    public record ProposalResponse(Long id, ProposalKind kind, ProposalStatus status, Long topicId,
                                   String topicPath, Long targetId, String label, String reason,
                                   Long baseVersion, JsonNode payload, Instant createdAt, Instant decidedAt) {
    }
}
