package com.codegym.exercise;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SubmissionRepository extends JpaRepository<Submission, Long> {
    Optional<Submission> findFirstByExerciseIdAndStatusOrderByIdDesc(Long exerciseId, String status);
    List<Submission> findTop20ByExerciseIdAndStatusNotOrderByIdDesc(Long exerciseId, String status);

    @Modifying
    @Query("delete from Submission s where s.exerciseId = :exerciseId")
    int deleteAllByExerciseId(@Param("exerciseId") Long exerciseId);

    /** Esercizi con almeno una esecuzione superata (status PASSED). */
    @Query("select distinct s.exerciseId from Submission s where s.status = 'PASSED'")
    List<Long> findSolvedExerciseIds();

    /** Quanti esercizi dell'argomento hanno almeno una esecuzione superata. */
    @Query("select count(distinct s.exerciseId) from Submission s where s.status = 'PASSED' "
            + "and s.exerciseId in (select e.id from Exercise e where e.topicId = :topicId)")
    long countSolvedInTopic(@Param("topicId") Long topicId);
}
