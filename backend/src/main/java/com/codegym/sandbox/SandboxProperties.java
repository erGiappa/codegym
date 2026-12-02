package com.codegym.sandbox;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Configurazione della sandbox, letta dal blocco "codegym.sandbox" di application.yml. */
@ConfigurationProperties(prefix = "codegym.sandbox")
public record SandboxProperties(String dockerCommand, String image, int concurrency, Duration queueWait) {
}
