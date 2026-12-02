package com.codegym.ollama;

/** Ollama ha risposto, ma il contenuto non è il JSON atteso. */
public class OllamaResponseException extends RuntimeException {

    public OllamaResponseException(String message) {
        super(message);
    }

    public OllamaResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
