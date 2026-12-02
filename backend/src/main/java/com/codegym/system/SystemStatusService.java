package com.codegym.system;

import java.time.Duration;
import java.util.List;
import java.util.Map;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.codegym.common.config.CodeGymProperties;

/**
 * Verifica la raggiungibilità dei servizi da cui dipende il backend.
 */
@Service
public class SystemStatusService {

    private final JdbcTemplate jdbc;
    private final RestClient ollama;

    public SystemStatusService(JdbcTemplate jdbc, CodeGymProperties properties) {
        this.jdbc = jdbc;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(3));
        this.ollama = RestClient.builder()
                .baseUrl(properties.ollama().baseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    public SystemStatus check() {
        return new SystemStatus(checkDatabase(), checkOllama());
    }

    private ServiceStatus checkDatabase() {
        try {
            String version = jdbc.queryForObject("SHOW server_version", String.class);
            return ServiceStatus.up("PostgreSQL " + version);
        } catch (Exception e) {
            return ServiceStatus.down(e.getMessage());
        }
    }

    @SuppressWarnings("unchecked")
    private ServiceStatus checkOllama() {
        try {
            Map<String, Object> version = ollama.get().uri("/api/version").retrieve().body(Map.class);
            Map<String, Object> tags = ollama.get().uri("/api/tags").retrieve().body(Map.class);
            List<Map<String, Object>> models = (List<Map<String, Object>>) tags.getOrDefault("models", List.of());
            List<String> names = models.stream().map(m -> String.valueOf(m.get("name"))).toList();
            String detail = "Ollama " + version.get("version")
                    + (names.isEmpty() ? " (nessun modello installato)" : " — modelli: " + String.join(", ", names));
            return ServiceStatus.up(detail);
        } catch (Exception e) {
            return ServiceStatus.down(e.getMessage());
        }
    }

    public record SystemStatus(ServiceStatus database, ServiceStatus ollama) {
    }

    public record ServiceStatus(boolean up, String detail) {

        static ServiceStatus up(String detail) {
            return new ServiceStatus(true, detail);
        }

        static ServiceStatus down(String detail) {
            return new ServiceStatus(false, detail);
        }
    }
}
