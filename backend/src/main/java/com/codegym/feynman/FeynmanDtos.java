package com.codegym.feynman;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contratti dell'API Feynman. */
public final class FeynmanDtos {

    private FeynmanDtos() {
    }

    public record AttemptRequest(
            @NotBlank(message = "La spiegazione è obbligatoria")
            @Size(max = 4000, message = "Massimo 4000 caratteri")
            String explanation) {
    }

    /** Un tentativo con la sua valutazione. `passed` riflette la soglia {@link FeynmanRules#PASS_SCORE}. */
    public record AttemptResponse(Long id, int sortOrder, String explanation, int score, boolean passed,
                                  FeynmanEvaluation evaluation, Instant createdAt) {
    }

    /** Riepilogo di una sessione per il coach: solo punteggi e lacune, senza il testo delle spiegazioni. */
    public record SessionSummary(Long id, FeynmanStatus status, Integer bestScore, Instant createdAt,
                                 List<AttemptSummary> attempts) {
    }

    public record AttemptSummary(int sortOrder, int score, List<String> gaps) {
    }

    /** Sessione con tutti i suoi tentativi, dal più vecchio al più recente. */
    public record SessionResponse(Long id, Long topicId, FeynmanStatus status, Integer bestScore,
                                  Instant passedAt, Instant createdAt, List<AttemptResponse> attempts) {
    }
}
