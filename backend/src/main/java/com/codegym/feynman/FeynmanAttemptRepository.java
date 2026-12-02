package com.codegym.feynman;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FeynmanAttemptRepository extends JpaRepository<FeynmanAttempt, Long> {

    List<FeynmanAttempt> findBySessionIdOrderBySortOrderAsc(Long sessionId);

    Optional<FeynmanAttempt> findFirstBySessionIdOrderBySortOrderDesc(Long sessionId);
}
