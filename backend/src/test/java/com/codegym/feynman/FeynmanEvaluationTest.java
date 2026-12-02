package com.codegym.feynman;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class FeynmanEvaluationTest {

    @Test
    void clampsScoreIntoRange() {
        assertThat(new FeynmanEvaluation(150, null, null, null, null).score()).isEqualTo(100);
        assertThat(new FeynmanEvaluation(-20, null, null, null, null).score()).isEqualTo(0);
        assertThat(new FeynmanEvaluation(72, null, null, null, null).score()).isEqualTo(72);
    }

    @Test
    void dropsBlankAndNullItemsAndNullListsBecomeEmpty() {
        FeynmanEvaluation e = new FeynmanEvaluation(50, Arrays.asList("  ", null, " Ricorsione "), null, null, List.of("   "));

        assertThat(e.correctConcepts()).containsExactly("Ricorsione");
        assertThat(e.gaps()).isEmpty();
        assertThat(e.conceptualErrors()).isEmpty();
        assertThat(e.followUpQuestions()).isEmpty();
    }

    @Test
    void capsListSizeAndTextLength() {
        List<String> many = java.util.stream.IntStream.range(0, 30).mapToObj(i -> "gap " + i).toList();
        String longText = "x".repeat(2000);

        FeynmanEvaluation e = new FeynmanEvaluation(10, many, List.of(longText), null, null);

        assertThat(e.correctConcepts()).hasSize(FeynmanEvaluation.MAX_ITEMS);
        assertThat(e.gaps().get(0)).hasSize(FeynmanEvaluation.MAX_TEXT_CHARS + 1).endsWith("…");
    }

    @Test
    void dropsEmptyConceptualErrors() {
        FeynmanEvaluation e = new FeynmanEvaluation(40, null, null,
                List.of(new FeynmanEvaluation.ConceptualError("", ""),
                        new FeynmanEvaluation.ConceptualError("La lista è sempre piena", "Una lista può essere vuota")),
                null);

        assertThat(e.conceptualErrors()).containsExactly(
                new FeynmanEvaluation.ConceptualError("La lista è sempre piena", "Una lista può essere vuota"));
    }

    @Test
    void passThresholdIsInclusive() {
        assertThat(FeynmanRules.passed(FeynmanRules.PASS_SCORE)).isTrue();
        assertThat(FeynmanRules.passed(FeynmanRules.PASS_SCORE - 1)).isFalse();
    }

    @Test
    void stripsMarkdownFenceAroundJson() {
        assertThat(FeynmanEvaluator.stripFence("```json\n{\"score\": 80}\n```")).isEqualTo("{\"score\": 80}");
        assertThat(FeynmanEvaluator.stripFence("  {\"score\": 80}  ")).isEqualTo("{\"score\": 80}");
    }
}
