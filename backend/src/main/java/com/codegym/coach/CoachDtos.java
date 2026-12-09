package com.codegym.coach;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Contratti dell'API del coach. */
public final class CoachDtos {

    private CoachDtos() {
    }

    /**
     * Messaggio dello studente. `lessonId` o `exerciseId` indicano cosa sta guardando, così il coach
     * ha il materiale giusto nel contesto.
     */
    public record MessageRequest(
            @NotBlank(message = "Il messaggio è vuoto")
            @Size(max = CoachContext.MAX_USER_CHARS, message = "Massimo 2000 caratteri")
            String content,
            Long lessonId,
            Long exerciseId) {
    }

    public record MessageResponse(Long id, CoachRole role, String content, Instant createdAt) {
    }

    /**
     * Evento dello stream NDJSON: {@code delta} (pezzo di testo), {@code done} (turno concluso),
     * {@code error} (messaggio per l'utente, il turno non è stato salvato).
     */
    public record StreamEvent(String type, String text) {

        public static StreamEvent delta(String text) {
            return new StreamEvent("delta", text);
        }

        public static StreamEvent done() {
            return new StreamEvent("done", null);
        }

        public static StreamEvent error(String message) {
            return new StreamEvent("error", message);
        }
    }
}
