package com.codegym.progress;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import com.codegym.catalog.CatalogDtos.Crumb;

/** Contratti dell'API dei progressi. */
public final class ProgressDtos {

    private ProgressDtos() {
    }

    /** Avanzamento di un singolo argomento. `studiedAt` è null se nessuna lezione è stata aperta. */
    public record TopicProgressResponse(Long topicId, TopicStatus status, Instant studiedAt,
                                        int totalExercises, int solvedExercises) {
    }

    /** Statistiche globali. `topicsByStatus` contiene tutti e quattro gli stati, anche con valore 0. */
    public record Overview(int totalTopics, Map<TopicStatus, Long> topicsByStatus,
                           int totalExercises, int solvedExercises) {
    }

    /** Argomento con attività recente. `path` va da materia ad argomento, argomento incluso. */
    public record RecentTopic(Long topicId, String title, TopicStatus status, Instant updatedAt, List<Crumb> path) {
    }

    /** Esercizio non ancora superato. `path` va da materia ad argomento, argomento incluso. */
    public record PendingExercise(Long exerciseId, String title, List<Crumb> path) {
    }

    /** Sessione Feynman aperta e non ancora superata, con il punteggio migliore finora. `path` come sopra. */
    public record FeynmanReview(Long sessionId, Long topicId, String title, Integer bestScore, Instant updatedAt,
                                List<Crumb> path) {
    }

    public record Dashboard(Overview overview, List<RecentTopic> recentTopics, List<PendingExercise> pendingExercises,
                            List<FeynmanReview> feynmanReviews) {
    }
}
