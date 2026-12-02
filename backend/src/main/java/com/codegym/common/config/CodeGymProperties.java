package com.codegym.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configurazione applicativa letta dal blocco "codegym" di application.yml.
 */
@ConfigurationProperties(prefix = "codegym")
public record CodeGymProperties(Auth auth, Ollama ollama) {

    public record Auth(String username, String password) {
    }

    public record Ollama(String baseUrl, String model) {
    }
}
