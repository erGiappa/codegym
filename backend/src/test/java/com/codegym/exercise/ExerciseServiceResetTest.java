package com.codegym.exercise;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.codegym.catalog.CatalogService;
import com.codegym.catalog.NotFoundException;
import com.codegym.progress.ProgressService;
import com.codegym.sandbox.CodeExecutor;

class ExerciseServiceResetTest {

    private ExerciseRepository exercises;
    private SubmissionRepository submissions;
    private ProgressService progress;
    private ExerciseService service;

    @BeforeEach
    void setUp() {
        exercises = mock(ExerciseRepository.class);
        submissions = mock(SubmissionRepository.class);
        progress = mock(ProgressService.class);
        service = new ExerciseService(exercises, submissions, mock(CatalogService.class),
                mock(CodeExecutor.class), progress);
    }

    @Test
    void resetDeletesDraftAndRunsThenRefreshesTheTopicProgress() {
        Exercise exercise = mock(Exercise.class);
        when(exercise.getTopicId()).thenReturn(12L);
        when(exercises.findById(7L)).thenReturn(Optional.of(exercise));

        service.resetHistory(7L);

        verify(submissions).deleteAllByExerciseId(7L);
        verify(progress).refresh(12L);
    }

    @Test
    void resetOfUnknownExerciseFailsWithoutDeletingHistory() {
        when(exercises.findById(7L)).thenReturn(Optional.empty());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> service.resetHistory(7L))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(submissions, progress);
    }
}
