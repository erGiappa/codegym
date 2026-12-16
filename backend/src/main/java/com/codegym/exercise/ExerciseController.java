package com.codegym.exercise;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.codegym.common.security.Roles;
import com.codegym.exercise.ExerciseDtos.DraftRequest;
import com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import com.codegym.exercise.ExerciseDtos.ExerciseResponse;
import com.codegym.exercise.ExerciseDtos.ExerciseSummary;
import com.codegym.exercise.ExerciseDtos.RunRequest;
import com.codegym.exercise.ExerciseDtos.RunResponse;
import com.codegym.exercise.ExerciseDtos.SubmissionSummary;

import jakarta.validation.Valid;

/** API degli esercizi: CRUD, bozza autosalvata, esecuzione, storico e reset dello studente. */
@RestController
@RequestMapping("/api")
public class ExerciseController {

    private final ExerciseService service;

    public ExerciseController(ExerciseService service) {
        this.service = service;
    }

    @GetMapping("/topics/{topicId}/exercises")
    public List<ExerciseSummary> list(@PathVariable Long topicId) {
        return service.list(topicId);
    }

    @PostMapping("/topics/{topicId}/exercises")
    @ResponseStatus(HttpStatus.CREATED)
    public ExerciseResponse create(@PathVariable Long topicId, @Valid @RequestBody ExerciseRequest req) {
        return service.create(topicId, req);
    }

    @GetMapping("/exercises/{id}")
    public ExerciseResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/exercises/{id}")
    public ExerciseResponse update(@PathVariable Long id, @Valid @RequestBody ExerciseRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/exercises/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping("/exercises/{id}/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetHistory(@PathVariable Long id) {
        service.resetHistory(id);
    }

    @PutMapping("/exercises/{id}/draft")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void saveDraft(@PathVariable Long id, @Valid @RequestBody DraftRequest req) {
        service.saveDraft(id, req.code());
    }

    @PostMapping("/exercises/{id}/runs")
    public RunResponse run(@PathVariable Long id, @Valid @RequestBody RunRequest req, Authentication authentication) {
        // L'admin prova gli esercizi senza far progredire lo studio: la prova non viene salvata.
        return service.run(id, req.code(), !Roles.isAdmin(authentication));
    }

    @GetMapping("/exercises/{id}/submissions")
    public List<SubmissionSummary> history(@PathVariable Long id) {
        return service.history(id);
    }
}
