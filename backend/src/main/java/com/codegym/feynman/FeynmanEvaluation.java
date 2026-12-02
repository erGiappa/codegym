package com.codegym.feynman;

import java.util.List;
import java.util.Objects;

/**
 * Valutazione di una spiegazione. Il modello è un fornitore non affidabile: il costruttore compatto
 * ripulisce l'output (punteggio nei limiti, liste senza vuoti, testi e liste di dimensione ragionevole)
 * così che il resto del codice possa fidarsi dei dati.
 */
public record FeynmanEvaluation(
        int score,
        List<String> correctConcepts,
        List<String> gaps,
        List<ConceptualError> conceptualErrors,
        List<String> followUpQuestions) {

    static final int MAX_ITEMS = 10;
    static final int MAX_TEXT_CHARS = 500;

    public FeynmanEvaluation {
        score = Math.max(0, Math.min(100, score));
        correctConcepts = texts(correctConcepts);
        gaps = texts(gaps);
        followUpQuestions = texts(followUpQuestions);
        conceptualErrors = conceptualErrors == null ? List.of() : conceptualErrors.stream()
                .filter(Objects::nonNull)
                .map(e -> new ConceptualError(clip(e.statement()), clip(e.correction())))
                .filter(e -> !e.statement().isEmpty() || !e.correction().isEmpty())
                .limit(MAX_ITEMS)
                .toList();
    }

    /** Un'affermazione errata della spiegazione e la sua correzione secondo il materiale. */
    public record ConceptualError(String statement, String correction) {
    }

    private static List<String> texts(List<String> values) {
        if (values == null) {
            return List.of();
        }
        return values.stream()
                .filter(Objects::nonNull)
                .map(FeynmanEvaluation::clip)
                .filter(s -> !s.isEmpty())
                .limit(MAX_ITEMS)
                .toList();
    }

    private static String clip(String value) {
        if (value == null) {
            return "";
        }
        String s = value.strip();
        return s.length() <= MAX_TEXT_CHARS ? s : s.substring(0, MAX_TEXT_CHARS) + "…";
    }
}
