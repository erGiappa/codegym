package com.codegym.coach;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.codegym.catalog.LessonRepository;
import com.codegym.exercise.ExerciseRepository;
import com.codegym.exercise.SubmissionRepository;
import com.codegym.feynman.FeynmanService;
import com.codegym.progress.ProgressService;

import tools.jackson.databind.ObjectMapper;

/**
 * Tool di sola lettura del coach. Il coach non può scrivere su contenuti o progressi: le proposte di
 * modifica arrivano in una fase successiva e passano dall'approvazione dell'utente.
 * Il materiale restituito è limitato in dimensione, per restare nella finestra di contesto.
 */
@Component
public class CoachTools implements CoachLoop.Tools {

    private static final Logger log = LoggerFactory.getLogger(CoachTools.class);

    /** Esecuzioni recenti mostrate al coach per un esercizio. */
    static final int SUBMISSIONS = 3;
    static final int SUBMISSION_CODE_CHARS = 1200;

    /** Definizioni in formato Ollama. */
    static final List<Map<String, Object>> SPECS = List.of(
            tool("getLesson", "Contenuto in Markdown di una lezione", "lessonId", "Id della lezione", true),
            tool("getExercise", "Consegna e codice iniziale di un esercizio (senza test)", "exerciseId", "Id dell'esercizio (nel contesto: «Esercizio in corso»)", true),
            tool("getLastSubmissions", "Ultime esecuzioni dello studente per un esercizio, con il codice inviato",
                    "exerciseId", "Id dell'esercizio", true),
            tool("getTopicProgress", "Stato di avanzamento di un argomento e numero di esercizi risolti",
                    "topicId", "Id dell'argomento (nel contesto: «Argomento (id N)»)", true),
            tool("getFeynmanHistory", "Punteggi e lacune delle ultime sessioni Feynman di un argomento",
                    "topicId", "Id dell'argomento (nel contesto: «Argomento (id N)»)", true),
            tool("getLearnerMemory", "Note del coach sullo studente (argomento e generali)",
                    "topicId", "Id dell'argomento (nel contesto: «Argomento (id N)»)", false));

    private final LessonRepository lessons;
    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;
    private final ProgressService progress;
    private final FeynmanService feynman;
    private final CoachMemory memory;
    private final ObjectMapper mapper;

    public CoachTools(LessonRepository lessons, ExerciseRepository exercises, SubmissionRepository submissions,
                      ProgressService progress, FeynmanService feynman, CoachMemory memory, ObjectMapper mapper) {
        this.lessons = lessons;
        this.exercises = exercises;
        this.submissions = submissions;
        this.progress = progress;
        this.feynman = feynman;
        this.memory = memory;
        this.mapper = mapper;
    }

    @Override
    public String execute(String name, Map<String, Object> arguments) {
        log.info("Coach tool {} {}", name, arguments);
        try {
            Object result = switch (name) {
                case "getLesson" -> lesson(id(arguments, "lessonId"));
                case "getExercise" -> exercise(id(arguments, "exerciseId"));
                case "getLastSubmissions" -> lastSubmissions(id(arguments, "exerciseId"));
                case "getTopicProgress" -> progress.topicProgress(id(arguments, "topicId"));
                case "getFeynmanHistory" -> feynman.topicHistory(id(arguments, "topicId"));
                case "getLearnerMemory" -> memoryNotes(arguments);
                default -> Map.of("error", "Tool sconosciuto: " + name);
            };
            return CoachContext.clip(mapper.writeValueAsString(result), CoachContext.TOOL_RESULT_CHARS);
        } catch (IllegalArgumentException e) {
            return "{\"error\":\"" + e.getMessage() + "\"}";
        } catch (RuntimeException e) {
            return "{\"error\":\"Dato non disponibile per questo tool\"}";
        }
    }

    private LessonView lesson(Long id) {
        var lesson = lessons.findById(id).orElseThrow(() -> new IllegalArgumentException("Lezione non trovata"));
        return new LessonView(lesson.getTitle(), CoachContext.clip(lesson.getContent(), CoachContext.TOOL_RESULT_CHARS));
    }

    private ExerciseView exercise(Long id) {
        var exercise = exercises.findById(id).orElseThrow(() -> new IllegalArgumentException("Esercizio non trovato"));
        // I test case non vengono esposti: il coach non deve conoscere l'output atteso.
        return new ExerciseView(exercise.getTitle(),
                CoachContext.clip(exercise.getStatement(), CoachContext.TOOL_RESULT_CHARS),
                CoachContext.clip(exercise.getStarterCode(), 600));
    }

    private List<SubmissionView> lastSubmissions(Long exerciseId) {
        return submissions.findTop20ByExerciseIdAndStatusNotOrderByIdDesc(exerciseId, "DRAFT").stream()
                .limit(SUBMISSIONS)
                .map(s -> new SubmissionView(s.getStatus(), s.getPassedCount(), s.getTotalCount(), s.getCreatedAt(),
                        CoachContext.clip(s.getCode(), SUBMISSION_CODE_CHARS)))
                .toList();
    }

    private List<String> memoryNotes(Map<String, Object> arguments) {
        // Senza topicId restituisce solo le note generali (la query per topic_id NULL non trova le altre).
        Long topicId = arguments.get("topicId") == null ? null : id(arguments, "topicId");
        return memory.recall(topicId);
    }

    /** Legge un id numerico dagli argomenti; il modello può inviarlo come numero o come testo. */
    static Long id(Map<String, Object> arguments, String key) {
        Object value = arguments.get(key);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value instanceof String text) {
            try {
                return Long.parseLong(text.strip());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Parametro non valido: " + key);
            }
        }
        throw new IllegalArgumentException("Parametro mancante: " + key);
    }

    private static Map<String, Object> tool(String name, String description, String param, String paramDescription,
                                            boolean required) {
        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", Map.of(
                                "type", "object",
                                "properties", Map.of(param, Map.of("type", "integer", "description", paramDescription)),
                                "required", required ? List.of(param) : List.of())));
    }

    record LessonView(String title, String content) {
    }

    record ExerciseView(String title, String statement, String starterCode) {
    }

    record SubmissionView(String status, Integer passed, Integer total, Instant createdAt, String code) {
    }
}
