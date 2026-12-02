package com.codegym.ollama;

/** Ollama non è raggiungibile, o non è in grado di servire la richiesta (modello assente, errore interno). */
public class OllamaUnavailableException extends RuntimeException {

    public OllamaUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
