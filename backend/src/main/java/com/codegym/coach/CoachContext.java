package com.codegym.coach;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import com.codegym.catalog.Lesson;
import com.codegym.exercise.Exercise;
import com.codegym.progress.TopicStatus;

/**
 * Composizione del contesto del coach entro la finestra di circa 8k token.
 * Il conteggio dei token è una stima conservativa (circa 3 caratteri per token): i testi dell'italiano
 * e del codice sono più lunghi per token, quindi il margine copre le approssimazioni.
 */
final class CoachContext {

    static final int MAX_CONTEXT_TOKENS = 8192;
    /** Spazio riservato alla risposta del modello. */
    static final int ANSWER_TOKENS = 1536;
    /** Spazio stimato per le definizioni dei tool, che Ollama inserisce nel prompt. */
    static final int TOOLS_OVERHEAD_TOKENS = 700;
    /** Budget per i messaggi (sistema, contesto, storico, tool). */
    static final int MESSAGE_TOKENS = MAX_CONTEXT_TOKENS - ANSWER_TOKENS - TOOLS_OVERHEAD_TOKENS;
    /** Quanto storico della conversazione entra nel prompt, dal più recente. */
    static final int HISTORY_TOKENS = 2500;
    static final int MAX_USER_CHARS = 2000;
    static final int TOOL_RESULT_CHARS = 1500;
    static final int TOPIC_CHARS = 6000;
    private static final int MESSAGE_OVERHEAD_TOKENS = 4;
    private static final int LESSON_CHARS = 3000;
    private static final int EXERCISE_CHARS = 1500;
    private static final int MEMORY_CHARS = 800;

    private CoachContext() {
    }

    static int estimateTokens(String text) {
        return text == null ? 0 : (text.length() + 2) / 3;
    }

    static int estimateTokens(List<Map<String, Object>> messages) {
        int total = 0;
        for (Map<String, Object> message : messages) {
            total += estimateTokens(String.valueOf(message.get("content"))) + MESSAGE_OVERHEAD_TOKENS;
        }
        return total;
    }

    /**
     * Rimuove i messaggi più vecchi di quelli di sistema (i primi due) finché il totale sta nel budget.
     * L'ultimo messaggio, cioè la domanda corrente, non viene mai rimosso.
     */
    static void fit(List<Map<String, Object>> messages) {
        while (estimateTokens(messages) > MESSAGE_TOKENS && messages.size() > 3) {
            messages.remove(2);
        }
    }

    /**
     * Sceglie i messaggi più recenti che entrano nel budget dello storico.
     *
     * @param newestFirst messaggi salvati, dal più recente
     * @return messaggi in ordine cronologico, pronti per il prompt
     */
    static List<Map<String, Object>> recentHistory(List<CoachMessage> newestFirst) {
        List<Map<String, Object>> picked = new ArrayList<>();
        int used = 0;
        for (CoachMessage message : newestFirst) {
            int cost = estimateTokens(message.getContent()) + MESSAGE_OVERHEAD_TOKENS;
            if (used + cost > HISTORY_TOKENS) {
                break;
            }
            used += cost;
            picked.add(CoachLoop.message(message.getRole() == CoachRole.USER ? "user" : "assistant", message.getContent()));
        }
        Collections.reverse(picked);
        return picked;
    }

    /** Testo di contesto sull'argomento: stato, lezione o esercizio correnti, memoria dell'apprendente. */
    static String describeTopic(Long topicId, String breadcrumb, TopicStatus status, List<String> lessonTitles,
                                Lesson lesson, Exercise exercise, List<String> memory) {
        StringBuilder sb = new StringBuilder();
        // Gli id servono ai tool: il coach li usa così come sono scritti qui.
        sb.append("Argomento (id ").append(topicId).append("): ").append(breadcrumb).append('\n');
        sb.append("Stato dell'argomento: ").append(status).append('\n');
        sb.append("Lezioni dell'argomento: ").append(String.join("; ", lessonTitles)).append('\n');
        if (lesson != null) {
            sb.append("\nLezione che lo studente sta leggendo (id ").append(lesson.getId()).append("): ")
                    .append(lesson.getTitle()).append('\n');
            sb.append("<<<\n").append(clip(lesson.getContent(), LESSON_CHARS)).append("\n>>>\n");
        }
        if (exercise != null) {
            sb.append("\nEsercizio in corso (id ").append(exercise.getId()).append("): ").append(exercise.getTitle()).append('\n');
            sb.append("<<<\n").append(clip(exercise.getStatement(), EXERCISE_CHARS)).append("\n>>>\n");
        }
        if (!memory.isEmpty()) {
            sb.append("\nMemoria dello studente (note del coach):\n");
            for (String note : memory) {
                sb.append("- ").append(note).append('\n');
            }
        }
        return clip(sb.toString(), TOPIC_CHARS);
    }

    static String clip(String text, int max) {
        if (text == null) {
            return "";
        }
        return text.length() <= max ? text : text.substring(0, max) + "…";
    }
}
