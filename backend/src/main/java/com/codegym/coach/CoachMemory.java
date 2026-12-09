package com.codegym.coach;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Memoria a lungo termine dell'apprendente. Le note sono scritte dal coach senza approvazione (decisione
 * di progetto): per questo vengono ripulite e limitate prima del salvataggio.
 */
@Service
public class CoachMemory {

    static final int MAX_NOTES_PER_TURN = 3;
    static final int MAX_NOTE_CHARS = 300;
    private static final int RECALL_TOPIC = 10;

    private final LearnerMemoryRepository notes;

    public CoachMemory(LearnerMemoryRepository notes) {
        this.notes = notes;
    }

    /** Note dell'argomento e note generali, dalla più recente, per il contesto del coach. */
    @Transactional(readOnly = true)
    public List<String> recall(Long topicId) {
        List<String> result = new ArrayList<>();
        notes.findTop10ByTopicIdOrderByIdDesc(topicId).forEach(n -> result.add(n.getNote()));
        notes.findTop5ByTopicIdIsNullOrderByIdDesc().forEach(n -> result.add(n.getNote()));
        return result.stream().limit(RECALL_TOPIC + 5L).toList();
    }

    /**
     * Salva le note nuove dell'argomento. Una nota viene scartata se è uguale a una già presente, o se
     * ne contiene una già presente (o ne è contenuta): così le riformulazioni non si accumulano.
     */
    @Transactional
    public void remember(Long topicId, List<String> candidates) {
        List<String> known = new ArrayList<>();
        for (String note : recall(topicId)) {
            known.add(normalize(note));
        }
        for (String note : sanitize(candidates)) {
            String normalized = normalize(note);
            if (known.stream().noneMatch(k -> k.contains(normalized) || normalized.contains(k))) {
                known.add(normalized);
                notes.save(new LearnerMemory(topicId, note));
            }
        }
    }

    /** Toglie righe vuote e duplicate, taglia le note lunghe e ne tiene al massimo {@link #MAX_NOTES_PER_TURN}. */
    static List<String> sanitize(List<String> candidates) {
        if (candidates == null) {
            return List.of();
        }
        List<String> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (String raw : candidates) {
            if (raw == null) {
                continue;
            }
            String note = CoachContext.clip(raw.strip().replaceAll("\\s+", " "), MAX_NOTE_CHARS);
            if (note.isBlank() || !seen.add(normalize(note))) {
                continue;
            }
            result.add(note);
            if (result.size() == MAX_NOTES_PER_TURN) {
                break;
            }
        }
        return result;
    }

    private static String normalize(String note) {
        return note.strip().toLowerCase(Locale.ROOT);
    }
}
