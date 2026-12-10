package com.codegym.proposal;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.codegym.catalog.CatalogDtos.Crumb;
import com.codegym.catalog.CatalogDtos.LessonRequest;
import com.codegym.catalog.CatalogService;
import com.codegym.catalog.Lesson;
import com.codegym.catalog.LessonRepository;
import com.codegym.catalog.NotFoundException;
import com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import com.codegym.exercise.ExerciseService;
import com.codegym.progress.ProgressService;
import com.codegym.progress.TopicStatus;
import com.codegym.proposal.ProposalDtos.ProposalResponse;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import tools.jackson.databind.ObjectMapper;

/**
 * Proposte del coach. Creare una proposta non tocca contenuti né progressi: la modifica avviene solo
 * all'approvazione, eseguita con i servizi CRUD normali (stessa validazione e stesso optimistic locking).
 */
@Service
public class ProposalService {

    static final int MAX_REASON_CHARS = 500;

    private final AiProposalRepository proposals;
    private final CatalogService catalog;
    private final LessonRepository lessons;
    private final ExerciseService exercises;
    private final ProgressService progress;
    private final Validator validator;
    private final ObjectMapper mapper;

    public ProposalService(AiProposalRepository proposals, CatalogService catalog, LessonRepository lessons,
                           ExerciseService exercises, ProgressService progress, Validator validator,
                           ObjectMapper mapper) {
        this.proposals = proposals;
        this.catalog = catalog;
        this.lessons = lessons;
        this.exercises = exercises;
        this.progress = progress;
        this.validator = validator;
        this.mapper = mapper;
    }

    // ---------- Creazione (chiamata dal coach) ----------

    /** Errori di validazione e duplicati diventano {@link IllegalArgumentException}: il coach li riceve e può correggersi. */
    @Transactional
    public ProposalResponse proposeExercise(Long topicId, ExerciseRequest request, String reason) {
        catalog.topicPath(topicId);
        requireValid(request);
        String title = request.title().strip();
        if (proposals.existsByKindAndStatusAndTopicIdAndLabel(ProposalKind.EXERCISE_CREATE, ProposalStatus.PENDING,
                topicId, title)) {
            throw new IllegalArgumentException("Esiste già una proposta in attesa con il titolo «" + title + "»");
        }
        return save(ProposalKind.EXERCISE_CREATE, topicId, null, null, title, reason, request);
    }

    @Transactional
    public ProposalResponse proposeLessonEdit(Long topicId, Long lessonId, String title, String content, String reason) {
        Lesson lesson = lessons.findById(lessonId)
                .filter(l -> topicId.equals(l.getTopicId()))
                .orElseThrow(() -> new IllegalArgumentException("Lezione " + lessonId + " non trovata in questo argomento"));
        String newTitle = title == null || title.isBlank() ? lesson.getTitle() : title.strip();
        LessonRequest request = new LessonRequest(newTitle, content, lesson.getVersion());
        requireValid(request);
        if (proposals.existsByKindAndStatusAndTargetId(ProposalKind.LESSON_EDIT, ProposalStatus.PENDING, lessonId)) {
            throw new IllegalArgumentException("C'è già una modifica in attesa per questa lezione: va approvata o rifiutata prima");
        }
        return save(ProposalKind.LESSON_EDIT, topicId, lessonId, lesson.getVersion(), newTitle, reason, request);
    }

    @Transactional
    public ProposalResponse proposeMastered(Long topicId, String reason) {
        List<Crumb> path = catalog.topicPath(topicId);
        if (progress.topicProgress(topicId).status() == TopicStatus.MASTERED) {
            throw new IllegalArgumentException("L'argomento è già padroneggiato");
        }
        if (proposals.existsByKindAndStatusAndTopicId(ProposalKind.PROGRESS_MASTERED, ProposalStatus.PENDING, topicId)) {
            throw new IllegalArgumentException("C'è già una proposta in attesa per questo argomento");
        }
        return save(ProposalKind.PROGRESS_MASTERED, topicId, null, null, path.get(path.size() - 1).title(), reason, Map.of());
    }

    // ---------- Decisione (admin) ----------

    @Transactional(readOnly = true)
    public List<ProposalResponse> list(ProposalStatus status) {
        List<AiProposal> found = status == null
                ? proposals.findAllByOrderByIdDesc()
                : proposals.findByStatusOrderByIdDesc(status);
        return found.stream().map(this::toResponse).toList();
    }

    /**
     * Esegue la proposta con i servizi CRUD. Se la lezione è cambiata dopo la proposta, la versione non
     * corrisponde e l'intera operazione viene annullata (409): la proposta resta in attesa.
     */
    @Transactional
    public ProposalResponse approve(Long id) {
        AiProposal proposal = lockPending(id);
        switch (proposal.getKind()) {
            case EXERCISE_CREATE -> exercises.create(proposal.getTopicId(), read(proposal, ExerciseRequest.class));
            case LESSON_EDIT -> {
                LessonRequest stored = read(proposal, LessonRequest.class);
                catalog.updateLesson(proposal.getTargetId(),
                        new LessonRequest(stored.title(), stored.content(), proposal.getBaseVersion()));
            }
            case PROGRESS_MASTERED -> progress.confirmMastered(proposal.getTopicId());
        }
        proposal.decide(ProposalStatus.APPROVED);
        return toResponse(proposal);
    }

    @Transactional
    public ProposalResponse reject(Long id) {
        AiProposal proposal = lockPending(id);
        proposal.decide(ProposalStatus.REJECTED);
        return toResponse(proposal);
    }

    // ---------- Supporto ----------

    private ProposalResponse save(ProposalKind kind, Long topicId, Long targetId, Long baseVersion, String label,
                                  String reason, Object payload) {
        String cleanReason = reason == null ? "" : clip(reason.strip(), MAX_REASON_CHARS);
        AiProposal saved = proposals.save(new AiProposal(kind, topicId, targetId, baseVersion,
                clip(label, 200), cleanReason, mapper.writeValueAsString(payload)));
        return toResponse(saved);
    }

    private AiProposal lockPending(Long id) {
        AiProposal proposal = proposals.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("Proposta", id));
        if (proposal.getStatus() != ProposalStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "La proposta è già stata decisa");
        }
        return proposal;
    }

    private <T> T read(AiProposal proposal, Class<T> type) {
        return mapper.readValue(proposal.getPayload(), type);
    }

    private <T> void requireValid(T request) {
        Set<ConstraintViolation<T>> violations = validator.validate(request);
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(violations.stream()
                    .map(ConstraintViolation::getMessage)
                    .sorted()
                    .collect(Collectors.joining("; ")));
        }
    }

    static String clip(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max);
    }

    ProposalResponse toResponse(AiProposal p) {
        List<Crumb> path = catalog.topicPath(p.getTopicId());
        String topicPath = path.stream().map(Crumb::title).collect(Collectors.joining(" › "));
        return new ProposalResponse(p.getId(), p.getKind(), p.getStatus(), p.getTopicId(), topicPath,
                p.getTargetId(), p.getLabel(), p.getReason(), p.getBaseVersion(),
                mapper.readTree(p.getPayload()), p.getCreatedAt(), p.getDecidedAt());
    }
}
