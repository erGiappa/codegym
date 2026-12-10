package com.codegym.progress;

import static com.codegym.progress.ProgressDtos.Dashboard;
import static com.codegym.progress.ProgressDtos.FeynmanReview;
import static com.codegym.progress.ProgressDtos.Overview;
import static com.codegym.progress.ProgressDtos.PendingExercise;
import static com.codegym.progress.ProgressDtos.RecentTopic;
import static com.codegym.progress.ProgressDtos.TopicProgressResponse;

import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codegym.catalog.CatalogDtos.Crumb;
import com.codegym.catalog.CatalogService;
import com.codegym.catalog.TopicRepository;
import com.codegym.exercise.Exercise;
import com.codegym.exercise.ExerciseRepository;
import com.codegym.exercise.SubmissionRepository;
import com.codegym.feynman.FeynmanSession;
import com.codegym.feynman.FeynmanSessionRepository;
import com.codegym.feynman.FeynmanStatus;

/**
 * Avanzamento degli argomenti. Lo stato è ricalcolato da {@link ProgressRules} ogni volta che cambia
 * qualcosa che lo influenza: apertura di una lezione, esecuzione di un esercizio, creazione o
 * eliminazione di un esercizio.
 */
@Service
public class ProgressService {

    static final int RECENT_LIMIT = 5;
    static final int PENDING_LIMIT = 10;

    private final TopicProgressRepository progress;
    private final TopicRepository topics;
    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;
    private final FeynmanSessionRepository feynmanSessions;
    private final CatalogService catalog;

    public ProgressService(TopicProgressRepository progress, TopicRepository topics, ExerciseRepository exercises,
                           SubmissionRepository submissions, FeynmanSessionRepository feynmanSessions,
                           CatalogService catalog) {
        this.progress = progress;
        this.topics = topics;
        this.exercises = exercises;
        this.submissions = submissions;
        this.feynmanSessions = feynmanSessions;
        this.catalog = catalog;
    }

    // ---------- Scritture ----------

    /** Registra l'apertura di una lezione dell'argomento. È idempotente: conserva la prima data. */
    @Transactional
    public void markStudied(Long topicId) {
        catalog.topicPath(topicId); // 404 se l'argomento non esiste
        TopicProgress p = findOrCreate(topicId);
        if (p.getStudiedAt() == null) {
            p.setStudiedAt(Instant.now());
        }
        recompute(p);
    }

    /** Conferma che l'argomento è padroneggiato (proposta approvata dall'admin). Lo stato non viene più ricalcolato. */
    @Transactional
    public void confirmMastered(Long topicId) {
        catalog.topicPath(topicId); // 404 se l'argomento non esiste
        TopicProgress p = findOrCreate(topicId);
        p.setMasteredConfirmed(true);
        recompute(p);
    }

    /** Ricalcola lo stato dopo un cambio di esercizi o esecuzioni dell'argomento. */
    @Transactional
    public void refresh(Long topicId) {
        recompute(findOrCreate(topicId));
    }

    // ---------- Letture ----------

    @Transactional(readOnly = true)
    public TopicProgressResponse topicProgress(Long topicId) {
        catalog.topicPath(topicId); // 404 se l'argomento non esiste
        TopicProgress p = progress.findById(topicId).orElse(null);
        int total = Math.toIntExact(exercises.countByTopicId(topicId));
        int solved = Math.toIntExact(submissions.countSolvedInTopic(topicId));
        return new TopicProgressResponse(topicId,
                p == null ? TopicStatus.NOT_STARTED : p.getStatus(),
                p == null ? null : p.getStudiedAt(),
                total, solved);
    }

    @Transactional(readOnly = true)
    public Dashboard dashboard() {
        Set<Long> solvedIds = new HashSet<>(submissions.findSolvedExerciseIds());

        Map<TopicStatus, Long> byStatus = new EnumMap<>(TopicStatus.class);
        for (TopicStatus s : TopicStatus.values()) {
            byStatus.put(s, 0L);
        }
        for (TopicProgress p : progress.findAll()) {
            byStatus.merge(p.getStatus(), 1L, Long::sum);
        }
        // Gli argomenti senza riga in topic_progress non hanno mai avuto attività: sono NOT_STARTED.
        long totalTopics = topics.count();
        long tracked = byStatus.values().stream().mapToLong(Long::longValue).sum();
        byStatus.put(TopicStatus.NOT_STARTED, byStatus.get(TopicStatus.NOT_STARTED) + Math.max(0, totalTopics - tracked));

        Overview overview = new Overview(Math.toIntExact(totalTopics), byStatus,
                Math.toIntExact(exercises.count()), solvedIds.size());

        List<RecentTopic> recent = new ArrayList<>();
        for (TopicProgress p : progress.findTop5ByStatusNotOrderByUpdatedAtDesc(TopicStatus.NOT_STARTED)) {
            List<Crumb> path = catalog.topicPath(p.getTopicId());
            recent.add(new RecentTopic(p.getTopicId(), path.get(path.size() - 1).title(), p.getStatus(),
                    p.getUpdatedAt(), path));
        }

        List<PendingExercise> pending = new ArrayList<>();
        for (Exercise e : exercises.findAll(Sort.by("id"))) {
            if (pending.size() >= PENDING_LIMIT) {
                break;
            }
            if (!solvedIds.contains(e.getId())) {
                pending.add(new PendingExercise(e.getId(), e.getTitle(), catalog.topicPath(e.getTopicId())));
            }
        }

        List<FeynmanReview> reviews = new ArrayList<>();
        for (FeynmanSession f : feynmanSessions.findTop5ByStatusAndBestScoreIsNotNullOrderByUpdatedAtDesc(FeynmanStatus.ACTIVE)) {
            List<Crumb> path = catalog.topicPath(f.getTopicId());
            reviews.add(new FeynmanReview(f.getId(), f.getTopicId(), path.get(path.size() - 1).title(),
                    f.getBestScore(), f.getUpdatedAt(), path));
        }

        return new Dashboard(overview, recent, pending, reviews);
    }

    // ---------- Supporto ----------

    private TopicProgress findOrCreate(Long topicId) {
        return progress.findById(topicId).orElseGet(() -> new TopicProgress(topicId));
    }

    private void recompute(TopicProgress p) {
        int total = Math.toIntExact(exercises.countByTopicId(p.getTopicId()));
        // Le due letture non sono atomiche: un esercizio creato o eliminato nel frattempo può
        // sfasare i conteggi. Il limite evita che un'esecuzione già salvata fallisca per questo.
        int solved = Math.min(total, Math.toIntExact(submissions.countSolvedInTopic(p.getTopicId())));
        boolean feynman = feynmanSessions.existsByTopicIdAndStatus(p.getTopicId(), FeynmanStatus.PASSED);
        TopicStatus computed = ProgressRules.status(p.getStudiedAt() != null, total, solved, feynman);
        p.setStatus(p.isMasteredConfirmed() ? TopicStatus.MASTERED : computed);
        progress.save(p);
    }
}
