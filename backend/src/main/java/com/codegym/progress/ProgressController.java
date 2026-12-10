package com.codegym.progress;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.codegym.common.security.Roles;
import com.codegym.progress.ProgressDtos.Dashboard;
import com.codegym.progress.ProgressDtos.TopicProgressResponse;

/** API dei progressi: stato per argomento, apertura delle lezioni e dashboard. */
@RestController
@RequestMapping("/api")
public class ProgressController {

    private final ProgressService service;

    public ProgressController(ProgressService service) {
        this.service = service;
    }

    @GetMapping("/topics/{id}/progress")
    public TopicProgressResponse topicProgress(@PathVariable Long id) {
        return service.topicProgress(id);
    }

    /** Chiamata dalla pagina della lezione: idempotente. */
    @PutMapping("/topics/{id}/progress/studied")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markStudied(@PathVariable Long id, Authentication authentication) {
        // L'admin apre le lezioni per modificarle: non deve risultare come studio dello studente.
        if (Roles.isAdmin(authentication)) {
            return;
        }
        service.markStudied(id);
    }

    @GetMapping("/progress/dashboard")
    public Dashboard dashboard() {
        return service.dashboard();
    }
}
