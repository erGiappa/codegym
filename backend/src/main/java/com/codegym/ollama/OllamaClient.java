package com.codegym.ollama;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import com.codegym.common.config.CodeGymProperties;

import tools.jackson.databind.ObjectMapper;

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
    /** Client JDK diretto per lo streaming (NDJSON): RestClient non espone le righe mentre arrivano. */
    private final HttpClient streamingHttp;
    private final ObjectMapper mapper;
    private final String model;
    private final String baseUrl;

    public OllamaClient(CodeGymProperties properties, ObjectMapper mapper) {
        this.baseUrl = properties.ollama().baseUrl();
        this.model = properties.ollama().model();
        this.mapper = mapper;
        this.streamingHttp = HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(streamingHttp);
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

    /**
     * Una risposta di chat in streaming con eventuali chiamate di tool. Il testo viene consegnato a
     * {@code onText} man mano che arriva; il ragionamento (thinking), se presente, viene scartato.
     *
     * @param messages  storico della conversazione (mappe {@code role}/{@code content}, e {@code tool_calls}
     *                  per i turni dell'assistente che hanno chiamato tool)
     * @param tools     definizioni dei tool in formato Ollama, oppure {@code null} per non offrirne
     * @return il testo completo e le chiamate di tool richieste dal modello
     * @throws OllamaUnavailableException se Ollama non risponde o restituisce un errore
     */
    public ChatTurn chat(List<Map<String, Object>> messages, List<Map<String, Object>> tools, Consumer<String> onText) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("messages", messages);
        body.put("stream", true);
        // Con think=false questo modello scrive il ragionamento nel contenuto visibile: si lascia attivo
        // il thinking, che Ollama separa nel campo `thinking` e qui viene ignorato.
        body.put("think", true);
        body.put("options", Map.of("temperature", 0.2, "num_ctx", CONTEXT_TOKENS));
        if (tools != null && !tools.isEmpty()) {
            body.put("tools", tools);
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/api/chat"))
                    .timeout(READ_TIMEOUT)
                    .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)))
                    .build();
            HttpResponse<Stream<String>> response = streamingHttp.send(request, HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() >= 400) {
                response.body().close();
                throw new OllamaUnavailableException("Ollama ha risposto con errore " + response.statusCode()
                        + " (il modello \"" + model + "\" è installato?)", null);
            }
            StringBuilder text = new StringBuilder();
            List<ToolCall> calls = new ArrayList<>();
            try (Stream<String> lines = response.body()) {
                for (String line : (Iterable<String>) lines::iterator) {
                    if (line.isBlank()) {
                        continue;
                    }
                    ChatChunk chunk = mapper.readValue(line, ChatChunk.class);
                    if (chunk.message() == null) {
                        continue;
                    }
                    String delta = chunk.message().content();
                    if (delta != null && !delta.isEmpty()) {
                        text.append(delta);
                        onText.accept(delta);
                    }
                    if (chunk.message().toolCalls() != null) {
                        calls.addAll(chunk.message().toolCalls());
                    }
                }
            }
            return new ChatTurn(text.toString(), calls);
        } catch (IOException e) {
            throw new OllamaUnavailableException("Ollama non raggiungibile su " + baseUrl
                    + " (verifica che sia avviato e che il modello \"" + model + "\" sia installato)", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new OllamaUnavailableException("Richiesta al modello interrotta", e);
        }
    }

    /** Esito di un turno del modello: testo prodotto e tool richiesti (vuoti se la risposta è finale). */
    public record ChatTurn(String content, List<ToolCall> toolCalls) {
    }

    /** Chiamata di tool richiesta dal modello. Serializzata così com'è nello storico dei messaggi. */
    public record ToolCall(Function function) {
    }

    public record Function(String name, Map<String, Object> arguments) {
    }

    /** Un pezzo della risposta in streaming (una riga NDJSON). */
    record ChatChunk(Message message, boolean done) {
    }

    /** Solo i campi usati: Ollama restituisce molti altri dettagli che qui non servono. */
    record ChatResponse(Message message) {
    }

    record Message(String content, @JsonProperty("tool_calls") List<ToolCall> toolCalls) {
    }
}
