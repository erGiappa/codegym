package com.codegym.proposal;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;

public interface AiProposalRepository extends JpaRepository<AiProposal, Long> {

    List<AiProposal> findByStatusOrderByIdDesc(ProposalStatus status);

    List<AiProposal> findAllByOrderByIdDesc();

    boolean existsByKindAndStatusAndTargetId(ProposalKind kind, ProposalStatus status, Long targetId);

    boolean existsByKindAndStatusAndTopicIdAndLabel(ProposalKind kind, ProposalStatus status, Long topicId, String label);

    boolean existsByKindAndStatusAndTopicId(ProposalKind kind, ProposalStatus status, Long topicId);

    /** Blocca la riga durante la decisione: due approvazioni concorrenti non eseguono la modifica due volte. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from AiProposal p where p.id = :id")
    Optional<AiProposal> findByIdForUpdate(@Param("id") Long id);
}
