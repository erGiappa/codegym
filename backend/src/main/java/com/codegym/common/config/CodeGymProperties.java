package com.codegym.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurazione applicativa letta dal blocco "codegym" di application.yml.
 */
@ConfigurationProperties(prefix = "codegym")
public record CodeGymProperties(Auth auth, Ollama ollama) {

    /**
     * Admin: crea e modifica i contenuti. Studente (facoltativo: se la password è vuota l'account non esiste):
     * legge i contenuti, esegue gli esercizi e usa Feynman e il coach.
     */
    public record Auth(String username, String password, String studentUsername, String studentPassword) {
    }

    public record Ollama(String baseUrl, String model) {
    }
}
