package com.codegym.coach;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.codegym.ollama.OllamaClient.ChatTurn;
import com.codegym.ollama.OllamaClient.ToolCall;

/**
 * Ciclo di tool calling: il modello risponde, oppure chiede dei tool; i risultati tornano nel contesto e
 * il modello riprende. Al massimo {@link #MAX_ITERATIONS} chiamate al modello: all'ultima i tool non sono
 * più offerti, così il turno termina sempre con una risposta di testo.
 */
public final class CoachLoop {

    static final int MAX_ITERATIONS = 4;
    static final String FALLBACK = "Non riesco a formulare una risposta adesso. Prova a riformulare la domanda.";

    /** Il modello: in produzione {@code OllamaClient::chat}. */
    @FunctionalInterface
    public interface Model {
        ChatTurn chat(List<Map<String, Object>> messages, List<Map<String, Object>> tools, Consumer<String> onText);
    }

    /** Esecuzione dei tool: restituisce il risultato come testo (JSON), anche in caso di errore. */
    @FunctionalInterface
    public interface Tools {
        String execute(String name, Map<String, Object> arguments);
    }

    private final Model model;
    private final Tools tools;
    private final List<Map<String, Object>> specs;

    public CoachLoop(Model model, Tools tools, List<Map<String, Object>> specs) {
        this.model = model;
        this.tools = tools;
        this.specs = specs;
    }

    /**
     * Esegue il turno. {@code messages} cresce con i messaggi dell'assistente e i risultati dei tool.
     *
     * @param onText riceve il testo man mano che il modello lo produce
     * @return la risposta finale dell'assistente
     */
    public String run(List<Map<String, Object>> messages, Consumer<String> onText) {
        for (int i = 0; i < MAX_ITERATIONS; i++) {
            boolean lastCall = i == MAX_ITERATIONS - 1;
            ChatTurn turn = model.chat(messages, lastCall ? null : specs, onText);
            if (turn.toolCalls() == null || turn.toolCalls().isEmpty() || lastCall) {
                String text = turn.content() == null ? "" : turn.content().strip();
                return text.isEmpty() ? FALLBACK : text;
            }
            messages.add(assistantMessage(turn));
            for (ToolCall call : turn.toolCalls()) {
                Map<String, Object> arguments = call.function().arguments() == null
                        ? Map.of() : call.function().arguments();
                messages.add(message("tool", tools.execute(call.function().name(), arguments)));
            }
        }
        return FALLBACK;
    }

    private static Map<String, Object> assistantMessage(ChatTurn turn) {
        Map<String, Object> message = message("assistant", turn.content() == null ? "" : turn.content());
        message.put("tool_calls", new ArrayList<>(turn.toolCalls()));
        return message;
    }

    static Map<String, Object> message(String role, String content) {
        Map<String, Object> message = new LinkedHashMap<>();
        message.put("role", role);
        message.put("content", content);
        return message;
    }
}
