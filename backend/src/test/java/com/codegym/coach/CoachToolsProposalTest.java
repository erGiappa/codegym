package com.codegym.coach;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import com.codegym.catalog.LessonRepository;
import com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import com.codegym.exercise.ExerciseRepository;
import com.codegym.exercise.SubmissionRepository;
import com.codegym.feynman.FeynmanService;
import com.codegym.progress.ProgressService;
import com.codegym.proposal.ProposalDtos.ProposalResponse;
import com.codegym.proposal.ProposalKind;
import com.codegym.proposal.ProposalService;
import com.codegym.proposal.ProposalStatus;

import tools.jackson.databind.json.JsonMapper;

class CoachToolsProposalTest {

    private final ProposalService proposals = mock(ProposalService.class);
    private final JsonMapper mapper = JsonMapper.builder().build();
    private final CoachTools tools = new CoachTools(mock(LessonRepository.class), mock(ExerciseRepository.class),
            mock(SubmissionRepository.class), mock(ProgressService.class), mock(FeynmanService.class),
            mock(CoachMemory.class), proposals, mapper);

    private static ProposalResponse proposal(long id) {
        return new ProposalResponse(id, ProposalKind.LESSON_EDIT, ProposalStatus.PENDING, 10L, "Materia › Argomento",
                4L, "Titolo", "motivo", 1L, null, null, null);
    }

    @Test
    void proposalsAreBoundToTheTurnTopicAndCappedPerTurn() {
        when(proposals.proposeLessonEdit(anyLong(), anyLong(), any(), anyString(), anyString()))
                .thenAnswer(inv -> proposal(1));
        var turn = tools.forTurn(10L);
        Map<String, Object> args = Map.of("lessonId", 4, "content", "# nuovo", "reason", "chiarisce");

        String first = turn.execute("proposeLessonEdit", args);
        String second = turn.execute("proposeLessonEdit", args);
        String third = turn.execute("proposeLessonEdit", args);

        assertThat(first).contains("\"status\":\"PENDING\"");
        assertThat(second).contains("\"status\":\"PENDING\"");
        assertThat(third).contains("\"error\"").contains("Limite raggiunto");
        // Il topic arriva dal turno, non dagli argomenti del modello.
        verify(proposals, times(2)).proposeLessonEdit(eq(10L), eq(4L), any(), eq("# nuovo"), eq("chiarisce"));
    }

    @Test
    void invalidToolArgumentsReturnJsonErrorWithoutCrashing() {
        var turn = tools.forTurn(10L);

        String result = turn.execute("proposeExercise", Map.of("title", "Somma", "statement", "x",
                "tests", "non è una lista", "reason", "r"));

        assertThat(result).startsWith("{\"error\":\"");
        assertThat(mapper.readTree(result).get("error").asText()).contains("caso di test");
        verify(proposals, never()).proposeExercise(anyLong(), any(), anyString());
    }

    @Test
    void exerciseTestsAreForwardedAsTypedRequest() {
        when(proposals.proposeExercise(anyLong(), any(), anyString())).thenAnswer(inv -> proposal(2));
        var turn = tools.forTurn(10L);

        turn.execute("proposeExercise", Map.of(
                "title", "Saluto",
                "statement", "Leggi un nome e stampa ciao <nome>",
                "tests", List.of(Map.of("stdin", "Mario", "expectedOutput", "ciao Mario")),
                "reason", "serve esercizio pratico"));

        var captor = org.mockito.ArgumentCaptor.forClass(ExerciseRequest.class);
        verify(proposals).proposeExercise(eq(10L), captor.capture(), eq("serve esercizio pratico"));
        assertThat(captor.getValue().title()).isEqualTo("Saluto");
        assertThat(captor.getValue().tests()).hasSize(1);
        assertThat(captor.getValue().tests().get(0).expectedOutput()).isEqualTo("ciao Mario");
    }
}
