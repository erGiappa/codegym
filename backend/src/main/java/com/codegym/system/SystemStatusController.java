package com.codegym.system;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class SystemStatusController {

    private final SystemStatusService statusService;

    public SystemStatusController(SystemStatusService statusService) {
        this.statusService = statusService;
    }

    /** Health check pubblico: indica solo che il backend risponde. */
    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }

    /** Stato dettagliato dei servizi collegati (solo utenti autenticati). */
    @GetMapping("/system/status")
    public SystemStatusService.SystemStatus status() {
        return statusService.check();
    }
}
