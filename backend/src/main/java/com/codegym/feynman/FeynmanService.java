package com.codegym.feynman;

import com.codegym.feynman.FeynmanDtos.AttemptResponse;
import com.codegym.feynman.FeynmanDtos.AttemptSummary;
import com.codegym.feynman.FeynmanDtos.SessionResponse;
import com.codegym.feynman.FeynmanDtos.SessionSummary;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import com.codegym.catalog.CatalogDtos.Crumb;
import com.codegym.catalog.CatalogService;
import com.codegym.catalog.Lesson;
import com.codegym.catalog.LessonRepository;
import com.codegym.progress.ProgressService;

/**
 * Sessioni Feynman. La valutazione chiama il modello locale, che può impiegare molto tempo: quella
 * parte gira fuori da qualsiasi transazione, e solo la scrittura del tentativo è transazionale.
 */
@Service
public class FeynmanService {

    private final FeynmanSessionRepository sessions;
    private final FeynmanAttemptRepository attempts;
    private final LessonRepository lessons;
    private final CatalogService catalog;
    private final FeynmanEvaluator evaluator;
    private final ProgressService progress;
    private final TransactionTemplate tx;
    /** Applicazione a utente singolo su una sola istanza: un lock in memoria basta. */
    private final Object openLock = new Object();

    public FeynmanService(FeynmanSessionRepository sessions, FeynmanAttemptRepository attempts,
                          LessonRepository lessons, CatalogService catalog, FeynmanEvaluator evaluator,
                          ProgressService progress, TransactionTemplate tx) {
        this.sessions = sessions;
        this.attempts = attempts;
        this.lessons = lessons;
        this.catalog = catalog;
        this.evaluator = evaluator;
        this.progress = progress;
        this.tx = tx;
    }

    /**
     * Restituisce la sessione aperta dell'argomento, o ne crea una se non esiste.
     * Il lock serializza le aperture concorrenti (es. StrictMode in sviluppo chiama due volte l'apertura):
     * senza di esso si potrebbero creare due sessioni attive. La transazione termina prima del rilascio
     * del lock, così la richiesta successiva vede la riga appena creata.
     */
    public SessionResponse open(Long topicId) {
        synchronized (openLock) {
            return tx.execute(status -> openInTransaction(topicId));
        }
    }

    private SessionResponse openInTransaction(Long topicId) {
        catalog.topicPath(topicId); // 404 se l'argomento non esiste
        FeynmanSession session = sessions.findFirstByTopicIdAndStatusOrderByIdDesc(topicId, FeynmanStatus.ACTIVE)
                .orElseGet(() -> sessions.save(new FeynmanSession(topicId)));
        return toResponse(session);
    }

    /** Cancella tutti i tentativi e le sessioni dell'argomento, quindi apre una sessione vuota. */
    @Transactional
    public SessionResponse resetTopic(Long topicId) {
        synchronized (openLock) {
            catalog.topicPath(topicId);
            attempts.deleteByTopicId(topicId);
            sessions.deleteByTopicId(topicId);
            FeynmanSession freshSession = sessions.save(new FeynmanSession(topicId));
            progress.refresh(topicId);
            return toResponse(freshSession);
        }
    }

    @Transactional(readOnly = true)
    public SessionResponse get(Long sessionId) {
        return toResponse(find(sessionId));
    }

    /** Storico sintetico delle ultime sessioni di un argomento, per il coach (punteggi e lacune). */
    @Transactional(readOnly = true)
    public List<SessionSummary> topicHistory(Long topicId) {
        return sessions.findTop3ByTopicIdOrderByIdDesc(topicId).stream()
                .map(s -> new SessionSummary(s.getId(), s.getStatus(), s.getBestScore(), s.getCreatedAt(),
                        attempts.findBySessionIdOrderBySortOrderAsc(s.getId()).stream()
                                .map(a -> summarize(a))
                                .toList()))
                .toList();
    }

    private AttemptSummary summarize(FeynmanAttempt attempt) {
        FeynmanEvaluation evaluation = evaluator.fromJson(attempt.getEvaluation());
        return new AttemptSummary(attempt.getSortOrder(), attempt.getScore(), evaluation.gaps());
    }

    /** Valuta una nuova spiegazione e la salva nella sessione. Chiamata lenta: nessuna transazione aperta. */
    public AttemptResponse attempt(Long sessionId, String explanation) {
        FeynmanSession session = find(sessionId);
        requireActive(session);

        String topicTitle = topicTitle(session.getTopicId());
        String reference = reference(session.getTopicId(), topicTitle);
        FeynmanEvaluation previous = attempts.findFirstBySessionIdOrderBySortOrderDesc(sessionId)
                .map(a -> evaluator.fromJson(a.getEvaluation()))
                .orElse(null);

        FeynmanEvaluation evaluation = evaluator.evaluate(topicTitle, reference, previous, explanation);
        return tx.execute(status -> record(sessionId, explanation, evaluation));
    }

    private AttemptResponse record(Long sessionId, String explanation, FeynmanEvaluation evaluation) {
        FeynmanSession session = find(sessionId);
        requireActive(session); // può essere cambiata nel frattempo da un'altra richiesta

        int sortOrder = attempts.findFirstBySessionIdOrderBySortOrderDesc(sessionId)
                .map(a -> a.getSortOrder() + 1)
                .orElse(1);
        FeynmanAttempt attempt = attempts.save(new FeynmanAttempt(sessionId, sortOrder, explanation,
                evaluation.score(), evaluator.toJson(evaluation)));

        session.setBestScore(session.getBestScore() == null
                ? evaluation.score()
                : Math.max(session.getBestScore(), evaluation.score()));
        boolean passed = FeynmanRules.passed(evaluation.score());
        if (passed) {
            session.setStatus(FeynmanStatus.PASSED);
            session.setPassedAt(Instant.now());
        }
        sessions.save(session);
        if (passed) {
            progress.refresh(session.getTopicId()); // la sessione superata può far diventare MASTERED l'argomento
        }
        return toAttemptResponse(attempt, evaluation);
    }

    // ---------- Supporto ----------

    private FeynmanSession find(Long sessionId) {
        return sessions.findById(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sessione Feynman non trovata"));
    }

    private static void requireActive(FeynmanSession session) {
        if (session.getStatus() != FeynmanStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Questa sessione è già stata superata: apri una nuova sessione per ripassare l'argomento.");
        }
    }

    private String topicTitle(Long topicId) {
        List<Crumb> path = catalog.topicPath(topicId);
        return path.get(path.size() - 1).title();
    }

    /** Testo delle lezioni dell'argomento, usato come riferimento. Senza materiale la valutazione non ha senso. */
    private String reference(Long topicId, String topicTitle) {
        String text = lessons.findByTopicIdOrderByIdAsc(topicId).stream()
                .filter(l -> l.getContent() != null && !l.getContent().isBlank())
                .map(FeynmanService::section)
                .collect(Collectors.joining("\n\n"));
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT,
                    "\"" + topicTitle + "\" non ha lezioni con contenuto: scrivi il materiale prima della valutazione Feynman.");
        }
        return text;
    }

    private static String section(Lesson lesson) {
        return "## " + lesson.getTitle() + "\n" + lesson.getContent().strip();
    }

    private SessionResponse toResponse(FeynmanSession session) {
        List<AttemptResponse> list = attempts.findBySessionIdOrderBySortOrderAsc(session.getId()).stream()
                .map(a -> toAttemptResponse(a, evaluator.fromJson(a.getEvaluation())))
                .toList();
        return new SessionResponse(session.getId(), session.getTopicId(), session.getStatus(),
                session.getBestScore(), session.getPassedAt(), session.getCreatedAt(), list);
    }

    private static AttemptResponse toAttemptResponse(FeynmanAttempt a, FeynmanEvaluation evaluation) {
        return new AttemptResponse(a.getId(), a.getSortOrder(), a.getExplanation(), a.getScore(),
                FeynmanRules.passed(a.getScore()), evaluation, a.getCreatedAt());
    }
}
