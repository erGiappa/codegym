package com.codegym.coach;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CoachContextTest {

    @Test
    void fitDropsOldestHistoryButKeepsSystemAndCurrentQuestion() {
        String big = "x".repeat(3000);
        List<Map<String, Object>> messages = new ArrayList<>();
        messages.add(CoachLoop.message("system", "sistema"));
        messages.add(CoachLoop.message("system", "contesto"));
        for (int i = 0; i < 12; i++) {
            messages.add(CoachLoop.message("user", big + i));
        }
        messages.add(CoachLoop.message("user", "domanda attuale"));

        CoachContext.fit(messages);

        assertThat(CoachContext.estimateTokens(messages)).isLessThanOrEqualTo(CoachContext.MESSAGE_TOKENS);
        assertThat(messages.get(0).get("content")).isEqualTo("sistema");
        assertThat(messages.get(1).get("content")).isEqualTo("contesto");
        assertThat(messages.get(messages.size() - 1).get("content")).isEqualTo("domanda attuale");
    }

    @Test
    void recentHistoryKeepsNewestMessagesInChronologicalOrder() {
        List<CoachMessage> newestFirst = new ArrayList<>();
        for (int i = 9; i >= 0; i--) {
            newestFirst.add(new CoachMessage(1L, i % 2 == 0 ? CoachRole.USER : CoachRole.ASSISTANT,
                    "m" + i + " " + "y".repeat(100)));
        }

        List<Map<String, Object>> picked = CoachContext.recentHistory(newestFirst);

        assertThat(picked).hasSize(10);
        assertThat((String) picked.get(0).get("content")).startsWith("m0 ");
        assertThat((String) picked.get(9).get("content")).startsWith("m9 ");
    }

    @Test
    void clipAddsEllipsisOnlyWhenCutting() {
        assertThat(CoachContext.clip("abc", 3)).isEqualTo("abc");
        assertThat(CoachContext.clip("abcdef", 3)).isEqualTo("abc…");
        assertThat(CoachContext.clip(null, 3)).isEmpty();
    }
}
