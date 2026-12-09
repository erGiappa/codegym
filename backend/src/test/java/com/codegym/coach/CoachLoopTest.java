package com.codegym.coach;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import org.junit.jupiter.api.Test;

import com.codegym.ollama.OllamaClient.ChatTurn;
import com.codegym.ollama.OllamaClient.Function;
import com.codegym.ollama.OllamaClient.ToolCall;

class CoachLoopTest {

    private static final List<Map<String, Object>> SPECS = List.of(Map.of("type", "function"));

    private static ToolCall call(String name, Map<String, Object> args) {
        return new ToolCall(new Function(name, args));
    }

    @Test
    void executesToolAndAnswersWithTheResultInContext() {
        List<List<Map<String, Object>>> seen = new ArrayList<>();
        CoachLoop.Model model = (messages, tools, onText) -> {
            seen.add(new ArrayList<>(messages));
            if (seen.size() == 1) {
                return new ChatTurn("", List.of(call("getTopicProgress", Map.of("topicId", 7))));
            }
            onText.accept("Hai risolto due esercizi. ");
            onText.accept("Quale ti blocca?");
            return new ChatTurn("Hai risolto due esercizi. Quale ti blocca?", List.of());
        };
        List<String> streamed = new ArrayList<>();
        CoachLoop.Tools tools = (name, args) -> "{\"solved\":2,\"name\":\"" + name + "\",\"id\":" + args.get("topicId") + "}";

        List<Map<String, Object>> messages = new ArrayList<>(List.of(CoachLoop.message("user", "Come vado?")));
        String answer = new CoachLoop(model, tools, SPECS).run(messages, streamed::add);

        assertThat(answer).isEqualTo("Hai risolto due esercizi. Quale ti blocca?");
        assertThat(streamed).containsExactly("Hai risolto due esercizi. ", "Quale ti blocca?");
        // Il secondo giro vede il tool e il suo risultato.
        assertThat(seen.get(1)).anySatisfy(m -> {
            assertThat(m.get("role")).isEqualTo("tool");
            assertThat((String) m.get("content")).contains("\"solved\":2", "\"id\":7");
        });
    }

    @Test
    void lastIterationOffersNoToolsSoTheTurnEndsWithText() {
        List<Boolean> toolsOffered = new ArrayList<>();
        CoachLoop.Model model = (messages, tools, onText) -> {
            toolsOffered.add(tools != null);
            if (tools != null) {
                return new ChatTurn("", List.of(call("getLesson", Map.of("lessonId", 1))));
            }
            return new ChatTurn("Ecco la domanda finale: cosa restituisce fact(0)?", List.of());
        };
        CoachLoop.Tools tools = (name, args) -> "{}";

        String answer = new CoachLoop(model, tools, SPECS)
                .run(new ArrayList<>(List.of(CoachLoop.message("user", "x"))), text -> { });

        assertThat(toolsOffered).hasSize(CoachLoop.MAX_ITERATIONS);
        assertThat(toolsOffered.get(CoachLoop.MAX_ITERATIONS - 1)).isFalse();
        assertThat(answer).isEqualTo("Ecco la domanda finale: cosa restituisce fact(0)?");
    }

    @Test
    void emptyAnswerBecomesFallbackMessage() {
        CoachLoop.Model model = (messages, tools, onText) -> new ChatTurn("   ", List.of());

        String answer = new CoachLoop(model, (n, a) -> "{}", SPECS)
                .run(new ArrayList<>(List.of(CoachLoop.message("user", "x"))), text -> { });

        assertThat(answer).isEqualTo(CoachLoop.FALLBACK);
    }
}
