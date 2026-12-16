package com.codegym.feynman;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeynmanAttemptRepository extends JpaRepository<FeynmanAttempt, Long> {

    List<FeynmanAttempt> findBySessionIdOrderBySortOrderAsc(Long sessionId);

    Optional<FeynmanAttempt> findFirstBySessionIdOrderBySortOrderDesc(Long sessionId);

    @Modifying
    @Query("delete from FeynmanAttempt a where a.sessionId in "
            + "(select s.id from FeynmanSession s where s.topicId = :topicId)")
    int deleteByTopicId(@Param("topicId") Long topicId);
}
