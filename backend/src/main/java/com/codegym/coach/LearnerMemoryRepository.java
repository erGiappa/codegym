package com.codegym.coach;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LearnerMemoryRepository extends JpaRepository<LearnerMemory, Long> {
    List<LearnerMemory> findTop10ByTopicIdOrderByIdDesc(Long topicId);

    List<LearnerMemory> findTop5ByTopicIdIsNullOrderByIdDesc();
}
