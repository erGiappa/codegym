package com.codegym.proposal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.codegym.catalog.CatalogDtos.Crumb;
import com.codegym.catalog.CatalogService;
import com.codegym.catalog.Lesson;
import com.codegym.catalog.LessonRepository;
import com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import com.codegym.exercise.ExerciseDtos.TestCaseDto;
import com.codegym.exercise.ExerciseService;
import com.codegym.progress.ProgressService;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import tools.jackson.databind.json.JsonMapper;

class ProposalServiceValidationTest {

    private AiProposalRepository repo;
    private LessonRepository lessons;
    private ProposalService service;

    @BeforeEach
    void setUp() {
        repo = mock(AiProposalRepository.class);
        lessons = mock(LessonRepository.class);
        CatalogService catalog = mock(CatalogService.class);
        when(catalog.topicPath(anyLong())).thenReturn(List.of(new Crumb("topic", 10L, "Argomento")));
        when(repo.save(any(AiProposal.class))).thenAnswer(inv -> inv.getArgument(0));
        Validator validator = Validation.buildDefaultValidatorFactory().getValidator();
        service = new ProposalService(repo, catalog, lessons, mock(ExerciseService.class), mock(ProgressService.class),
                validator, JsonMapper.builder().build());
    }

    @Test
    void exerciseWithoutTestCasesIsRejectedBeforeSaving() {
        ExerciseRequest noTests = new ExerciseRequest("Somma", "Somma due numeri", "", List.of(), null);

        assertThatThrownBy(() -> service.proposeExercise(10L, noTests, "motivo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("test case");
        verify(repo, never()).save(any());
    }

    @Test
    void exerciseWithValidTestsIsStoredPendingWithItsLabel() {
        ExerciseRequest ok = new ExerciseRequest("Somma", "Somma due numeri", "",
                List.of(new TestCaseDto("1 2", "3")), null);

        ProposalDtos.ProposalResponse created = service.proposeExercise(10L, ok, "motivo");

        assertThat(created.status()).isEqualTo(ProposalStatus.PENDING);
        assertThat(created.label()).isEqualTo("Somma");
        assertThat(created.topicPath()).isEqualTo("Argomento");
    }

    @Test
    void duplicatePendingExerciseTitleIsRejected() {
        when(repo.existsByKindAndStatusAndTopicIdAndLabel(ProposalKind.EXERCISE_CREATE, ProposalStatus.PENDING, 10L, "Somma"))
                .thenReturn(true);
        ExerciseRequest ok = new ExerciseRequest("Somma", "x", "", List.of(new TestCaseDto("", "3")), null);

        assertThatThrownBy(() -> service.proposeExercise(10L, ok, "motivo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("già una proposta");
    }

    @Test
    void lessonEditForAnotherTopicIsRejected() {
        Lesson lesson = mock(Lesson.class);
        when(lesson.getTopicId()).thenReturn(99L);
        when(lessons.findById(4L)).thenReturn(Optional.of(lesson));

        assertThatThrownBy(() -> service.proposeLessonEdit(10L, 4L, null, "# nuovo", "motivo"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("non trovata in questo argomento");
        verify(repo, never()).save(any());
    }

    @Test
    void reasonIsClippedToStoredLength() {
        ExerciseRequest ok = new ExerciseRequest("Somma", "x", "", List.of(new TestCaseDto("", "3")), null);
        String longReason = "a".repeat(900);

        ProposalDtos.ProposalResponse created = service.proposeExercise(10L, ok, longReason);

        assertThat(created.reason()).hasSize(ProposalService.MAX_REASON_CHARS);
    }
}
