package com.codegym.coach;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import com.codegym.coach.CoachDtos.MessageRequest;
import com.codegym.coach.CoachDtos.MessageResponse;
import com.codegym.coach.CoachDtos.StreamEvent;

import jakarta.validation.Valid;
import tools.jackson.databind.ObjectMapper;

/** API del coach: conversazione per argomento, risposta in streaming, memoria dell'apprendente. */
@RestController
@RequestMapping("/api/topics/{topicId}/coach")
public class CoachController {

    static final MediaType NDJSON = new MediaType("application", "x-ndjson");

    private final CoachService service;
    private final CoachMemory memory;
    private final ObjectMapper mapper;

    public CoachController(CoachService service, CoachMemory memory, ObjectMapper mapper) {
        this.service = service;
        this.memory = memory;
        this.mapper = mapper;
    }

    @GetMapping("/messages")
    public List<MessageResponse> history(@PathVariable Long topicId) {
        return service.history(topicId);
    }

    /** Ricomincia la conversazione dell'argomento (la memoria resta). */
    @DeleteMapping("/messages")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reset(@PathVariable Long topicId) {
        service.reset(topicId);
    }

    /**
     * Invia un messaggio e riceve la risposta come NDJSON: una riga per ogni evento {@link StreamEvent}.
     */
    @PostMapping(value = "/messages")
    public ResponseEntity<StreamingResponseBody> send(@PathVariable Long topicId,
                                                      @Valid @RequestBody MessageRequest request) {
        CoachService.Turn turn = service.start(topicId, request);
        StreamingResponseBody body = out -> service.run(turn, event -> writeEvent(out, event));
        return ResponseEntity.ok().contentType(NDJSON).body(body);
    }

    @GetMapping("/memory")
    public List<String> memory(@PathVariable Long topicId) {
        return memory.recall(topicId);
    }

    private void writeEvent(OutputStream out, StreamEvent event) {
        try {
            out.write(mapper.writeValueAsBytes(event));
            out.write('\n');
            out.flush();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
