package com.codegym.catalog;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.codegym.catalog.CatalogDtos.ContainerRequest;
import com.codegym.catalog.CatalogDtos.ContainerResponse;
import com.codegym.catalog.CatalogDtos.LessonRequest;
import com.codegym.catalog.CatalogDtos.LessonResponse;

import jakarta.validation.Valid;

/** API REST del catalogo: materie → moduli → argomenti → lezioni. */
@RestController
@RequestMapping("/api")
public class CatalogController {

    private final CatalogService service;

    public CatalogController(CatalogService service) {
        this.service = service;
    }

    // Materie
    @GetMapping("/subjects")
    public List<ContainerResponse> listSubjects() { return service.listSubjects(); }

    @PostMapping("/subjects")
    @ResponseStatus(HttpStatus.CREATED)
    public ContainerResponse createSubject(@Valid @RequestBody ContainerRequest req) { return service.createSubject(req); }

    @GetMapping("/subjects/{id}")
    public ContainerResponse getSubject(@PathVariable Long id) { return service.getSubject(id); }

    @PutMapping("/subjects/{id}")
    public ContainerResponse updateSubject(@PathVariable Long id, @Valid @RequestBody ContainerRequest req) {
        return service.updateSubject(id, req);
    }

    @DeleteMapping("/subjects/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSubject(@PathVariable Long id) { service.deleteSubject(id); }

    // Moduli
    @GetMapping("/subjects/{subjectId}/modules")
    public List<ContainerResponse> listModules(@PathVariable Long subjectId) { return service.listModules(subjectId); }

    @PostMapping("/subjects/{subjectId}/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ContainerResponse createModule(@PathVariable Long subjectId, @Valid @RequestBody ContainerRequest req) {
        return service.createModule(subjectId, req);
    }

    @GetMapping("/modules/{id}")
    public ContainerResponse getModule(@PathVariable Long id) { return service.getModule(id); }

    @PutMapping("/modules/{id}")
    public ContainerResponse updateModule(@PathVariable Long id, @Valid @RequestBody ContainerRequest req) {
        return service.updateModule(id, req);
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id) { service.deleteModule(id); }

    // Argomenti
    @GetMapping("/modules/{moduleId}/topics")
    public List<ContainerResponse> listTopics(@PathVariable Long moduleId) { return service.listTopics(moduleId); }

    @PostMapping("/modules/{moduleId}/topics")
    @ResponseStatus(HttpStatus.CREATED)
    public ContainerResponse createTopic(@PathVariable Long moduleId, @Valid @RequestBody ContainerRequest req) {
        return service.createTopic(moduleId, req);
    }

    @GetMapping("/topics/{id}")
    public ContainerResponse getTopic(@PathVariable Long id) { return service.getTopic(id); }

    @PutMapping("/topics/{id}")
    public ContainerResponse updateTopic(@PathVariable Long id, @Valid @RequestBody ContainerRequest req) {
        return service.updateTopic(id, req);
    }

    @DeleteMapping("/topics/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTopic(@PathVariable Long id) { service.deleteTopic(id); }

    // Lezioni
    @GetMapping("/topics/{topicId}/lessons")
    public List<LessonResponse> listLessons(@PathVariable Long topicId) { return service.listLessons(topicId); }

    @PostMapping("/topics/{topicId}/lessons")
    @ResponseStatus(HttpStatus.CREATED)
    public LessonResponse createLesson(@PathVariable Long topicId, @Valid @RequestBody LessonRequest req) {
        return service.createLesson(topicId, req);
    }

    @GetMapping("/lessons/{id}")
    public LessonResponse getLesson(@PathVariable Long id) { return service.getLesson(id); }

    @PutMapping("/lessons/{id}")
    public LessonResponse updateLesson(@PathVariable Long id, @Valid @RequestBody LessonRequest req) {
        return service.updateLesson(id, req);
    }

    @DeleteMapping("/lessons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteLesson(@PathVariable Long id) { service.deleteLesson(id); }
}
