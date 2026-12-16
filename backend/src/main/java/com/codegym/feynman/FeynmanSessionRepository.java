package com.codegym.feynman;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeynmanSessionRepository extends JpaRepository<FeynmanSession, Long> {

    Optional<FeynmanSession> findFirstByTopicIdAndStatusOrderByIdDesc(Long topicId, FeynmanStatus status);

    boolean existsByTopicIdAndStatus(Long topicId, FeynmanStatus status);

    /** Le ultime sessioni di un argomento (anche superate), dalla più recente. */
    List<FeynmanSession> findTop3ByTopicIdOrderByIdDesc(Long topicId);

    /** Sessioni ancora aperte con almeno un tentativo: i "ripassi" da completare. */
    List<FeynmanSession> findTop5ByStatusAndBestScoreIsNotNullOrderByUpdatedAtDesc(FeynmanStatus status);

    @Modifying
    @Query("delete from FeynmanSession s where s.topicId = :topicId")
    int deleteByTopicId(@Param("topicId") Long topicId);
}
