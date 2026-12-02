package com.codegym.catalog;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface LearningModuleRepository extends JpaRepository<LearningModule, Long> {
    List<LearningModule> findBySubjectIdOrderByIdAsc(Long subjectId);
}
