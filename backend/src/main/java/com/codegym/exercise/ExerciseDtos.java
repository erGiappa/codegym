package com.codegym.exercise;

import java.time.Instant;
import java.util.List;

import com.codegym.catalog.CatalogDtos.Crumb;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class ExerciseDtos {

    private ExerciseDtos() {
    }

    public record TestCaseDto(
            @Size(max = 10_000, message = "Input: massimo 10000 caratteri") String stdin,
            @Size(max = 10_000, message = "Output atteso: massimo 10000 caratteri") String expectedOutput) {
    }

    public record ExerciseRequest(
            @NotBlank(message = "Il titolo è obbligatorio") @Size(max = 200, message = "Massimo 200 caratteri") String title,
            @Size(max = 20_000, message = "Consegna: massimo 20000 caratteri") String statement,
            @Size(max = 20_000, message = "Codice iniziale: massimo 20000 caratteri") String starterCode,
            @NotNull(message = "Almeno un test case") @Size(min = 1, max = 20, message = "Da 1 a 20 test case")
            @Valid List<TestCaseDto> tests,
            Long version) {
    }

    public record ExerciseSummary(Long id, String title, Long version) {
    }

    public record ExerciseResponse(Long id, Long topicId, String title, String statement, String starterCode,
                                   Long version, List<TestCaseDto> tests, String draftCode, List<Crumb> breadcrumb) {
    }

    public record DraftRequest(@Size(max = 40_000, message = "Codice: massimo 40000 caratteri") String code) {
    }

    public record RunRequest(@NotBlank(message = "Il codice è vuoto")
                             @Size(max = 40_000, message = "Codice: massimo 40000 caratteri") String code) {
    }

    public record CaseResult(int position, String status, String stdin, String expectedOutput, String actualOutput,
                             boolean truncated) {
    }

    /** {@code submissionId} è null quando l'esecuzione non è stata salvata (test dell'admin). */
    public record RunResponse(Long submissionId, String status, String compileOutput, int passed, int total,
                              List<CaseResult> cases) {
    }

    public record SubmissionSummary(Long id, String status, Integer passed, Integer total, Instant createdAt) {
    }
}
