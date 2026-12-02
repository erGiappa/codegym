package com.codegym.ollama;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.codegym.common.config.CodeGymProperties;

/**
 * Client minimo per l'API di chat di Ollama (in esecuzione sull'host).
 * Le risposte sono vincolate a uno schema JSON tramite il campo `format`, così il modello non può
 * uscire dal formato atteso. Il ragionamento interno (thinking) è disattivato: per la valutazione
 * serve solo il JSON finale.
 */
@Component
public class OllamaClient {

    /** Un modello locale può impiegare decine di secondi per una valutazione: il timeout è largo. */
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(180);
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    /** Finestra di contesto esplicita: il default di Ollama (4096) è troppo piccolo per materiale + spiegazione. */
    private static final int CONTEXT_TOKENS = 8192;

    private final RestClient http;
    private final String model;
    private final String baseUrl;

    public OllamaClient(CodeGymProperties properties) {
        this.baseUrl = properties.ollama().baseUrl();
        this.model = properties.ollama().model();
        HttpClient jdkClient = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdkClient);
        factory.setReadTimeout(READ_TIMEOUT);
        this.http = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .build();
    }

    /**
     * Chiede una risposta che rispetta lo schema JSON dato.
     *
     * @return il contenuto testuale del messaggio dell'assistente (un documento JSON)
     * @throws OllamaUnavailableException se Ollama non risponde o restituisce un errore
     */
    public String generateJson(String system, String user, Map<String, Object> jsonSchema) {
        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", system),
                        Map.of("role", "user", "content", user)),
                "format", jsonSchema,
                "stream", false,
                "think", false,
                "options", Map.of("temperature", 0.2, "num_ctx", CONTEXT_TOKENS));
        try {
            ChatResponse response = http.post()
                    .uri("/api/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(ChatResponse.class);
            if (response == null || response.message() == null || response.message().content() == null) {
                throw new OllamaResponseException("Risposta vuota da Ollama");
            }
            return response.message().content();
        } catch (ResourceAccessException e) {
            throw new OllamaUnavailableException("Ollama non raggiungibile su " + baseUrl
                    + " (verifica che sia avviato e che il modello \"" + model + "\" sia installato)", e);
        } catch (RestClientResponseException e) {
            throw new OllamaUnavailableException("Ollama ha risposto con errore " + e.getStatusCode().value()
                    + " (il modello \"" + model + "\" è installato?)", e);
        }
    }

    /** Solo i campi usati: Ollama restituisce molti altri dettagli che qui non servono. */
    record ChatResponse(Message message) {
    }

    record Message(String content) {
    }
}
