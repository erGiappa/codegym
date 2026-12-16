package com.codegym.feynman;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.codegym.feynman.FeynmanDtos.AttemptRequest;
import com.codegym.feynman.FeynmanDtos.AttemptResponse;
import com.codegym.feynman.FeynmanDtos.SessionResponse;

import jakarta.validation.Valid;

/** API del metodo Feynman: sessione per argomento, tentativi di spiegazione con valutazione. */
@RestController
@RequestMapping("/api")
public class FeynmanController {

    private final FeynmanService service;

    public FeynmanController(FeynmanService service) {
        this.service = service;
    }

    /** Apre la sessione dell'argomento, o restituisce quella già aperta. */
    @PostMapping("/topics/{topicId}/feynman/sessions")
    public SessionResponse open(@PathVariable Long topicId) {
        return service.open(topicId);
    }

    @PostMapping("/topics/{topicId}/feynman/reset")
    public SessionResponse reset(@PathVariable Long topicId) {
        return service.resetTopic(topicId);
    }

    @GetMapping("/feynman/sessions/{id}")
    public SessionResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/feynman/sessions/{id}/attempts")
    @ResponseStatus(HttpStatus.CREATED)
    public AttemptResponse attempt(@PathVariable Long id, @Valid @RequestBody AttemptRequest req) {
        return service.attempt(id, req.explanation());
    }
}
