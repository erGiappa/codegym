package com.codegym.progress;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProgressRulesTest {

    @ParameterizedTest(name = "studiato={0}, esercizi={1}, superati={2}, feynman={3} -> {4}")
    @CsvSource({
            "false, 0, 0, false, NOT_STARTED",
            "false, 3, 0, false, NOT_STARTED",
            "true,  0, 0, false, STUDYING",
            "true,  3, 0, false, STUDYING",
            "false, 3, 1, false, PRACTICED",
            "true,  3, 2, false, PRACTICED",
            "false, 3, 3, true,  PRACTICED",  // tutti superati e Feynman, ma argomento non studiato
            "true,  3, 3, false, PRACTICED",  // tutti superati e studiato, ma manca la sessione Feynman
            "true,  3, 2, true,  PRACTICED",  // Feynman superato, esercizi ancora aperti
            "true,  3, 3, true,  MASTERED",
            "true,  1, 1, true,  MASTERED",
            "true,  0, 0, true,  STUDYING",   // senza esercizi un argomento non può diventare MASTERED
    })
    void assignsStatusFromFacts(boolean studied, int exercises, int solved, boolean feynman, TopicStatus expected) {
        assertThat(ProgressRules.status(studied, exercises, solved, feynman)).isEqualTo(expected);
    }

    @Test
    void rejectsNegativeCounts() {
        assertThatThrownBy(() -> ProgressRules.status(true, -1, 0, false))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> ProgressRules.status(true, 0, -1, false))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
