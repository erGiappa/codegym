package com.codegym.coach;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class CoachMemoryTest {

    @Test
    void sanitizeDropsBlankAndDuplicateNotesCaseInsensitively() {
        List<String> notes = CoachMemory.sanitize(Arrays.asList("  ", null, "Dimentica il caso base",
                "dimentica   il caso base", "Preferisce esempi concreti"));

        assertThat(notes).containsExactly("Dimentica il caso base", "Preferisce esempi concreti");
    }

    @Test
    void sanitizeLimitsCountAndLength() {
        List<String> notes = CoachMemory.sanitize(List.of("a", "b", "c", "d"));
        assertThat(notes).hasSize(CoachMemory.MAX_NOTES_PER_TURN);

        String longNote = "parola ".repeat(200);
        assertThat(CoachMemory.sanitize(List.of(longNote)).get(0)).hasSizeLessThanOrEqualTo(CoachMemory.MAX_NOTE_CHARS + 1);
    }

    @Test
    void sanitizeAcceptsMissingList() {
        assertThat(CoachMemory.sanitize(null)).isEmpty();
    }
}
