package com.codegym.exercise;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findFirstByExerciseIdAndStatusOrderByIdDesc(Long exerciseId, String status);
    List<Submission> findTop20ByExerciseIdAndStatusNotOrderByIdDesc(Long exerciseId, String status);
}
