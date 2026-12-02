package com.codegym.exercise;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ExerciseRepository extends JpaRepository<Exercise, Long> {
    List<Exercise> findByTopicIdOrderByIdAsc(Long topicId);
    long countByTopicId(Long topicId);
}
