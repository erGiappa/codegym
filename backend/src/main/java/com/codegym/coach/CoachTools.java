package com.codegym.coach;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import com.codegym.catalog.LessonRepository;
import com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import com.codegym.exercise.ExerciseDtos.TestCaseDto;
import com.codegym.exercise.ExerciseRepository;
import com.codegym.exercise.SubmissionRepository;
import com.codegym.feynman.FeynmanService;
import com.codegym.progress.ProgressService;
import com.codegym.proposal.ProposalDtos.ProposalResponse;
import com.codegym.proposal.ProposalService;

import tools.jackson.databind.ObjectMapper;

/**
 * Tool del coach. Quelli di lettura non modificano nulla. Quelli di proposta (proposeExercise,
 * proposeLessonEdit, proposeProgressUpdate) creano solo una riga in attesa: contenuti e progressi cambiano
 * soltanto quando l'admin approva. Ogni tool è legato all'argomento del turno, così il modello non può
 * scrivere su un argomento diverso.
 */
@Component
public class CoachTools {

    private static final Logger log = LoggerFactory.getLogger(CoachTools.class);

    /** Esecuzioni recenti mostrate al coach per un esercizio. */
    static final int SUBMISSIONS = 3;
    static final int SUBMISSION_CODE_CHARS = 1200;
    /** Proposte che il coach può creare in una singola risposta. */
    static final int MAX_PROPOSALS_PER_TURN = 2;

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
                    "topicId", "Id dell'argomento (nel contesto: «Argomento (id N)»)", false),
            proposeTool("proposeExercise",
                    "Propone un nuovo esercizio dell'argomento. L'admin lo approva o lo rifiuta: non viene creato subito.",
                    Map.of(
                            "title", Map.of("type", "string", "description", "Titolo breve"),
                            "statement", Map.of("type", "string", "description", "Consegna in Markdown"),
                            "starterCode", Map.of("type", "string", "description", "Codice iniziale facoltativo"),
                            "tests", Map.of("type", "array", "description", "Da 1 a 20 casi di test con input e output atteso",
                                    "items", Map.of("type", "object",
                                            "properties", Map.of(
                                                    "stdin", Map.of("type", "string"),
                                                    "expectedOutput", Map.of("type", "string")),
                                            "required", List.of("expectedOutput")))),
                    List.of("title", "statement", "tests", "reason")),
            proposeTool("proposeLessonEdit",
                    "Propone una nuova versione di una lezione dell'argomento. L'admin la approva o la rifiuta.",
                    Map.of(
                            "lessonId", Map.of("type", "integer", "description", "Id della lezione (nel contesto)"),
                            "content", Map.of("type", "string", "description", "Nuovo testo completo della lezione in Markdown"),
                            "title", Map.of("type", "string", "description", "Nuovo titolo facoltativo")),
                    List.of("lessonId", "content", "reason")),
            proposeTool("proposeProgressUpdate",
                    "Propone di segnare l'argomento come padroneggiato, quando le regole non lo fanno ancora risultare. "
                            + "Solo l'admin può confermare.",
                    Map.of(),
                    List.of("reason")));

    private final LessonRepository lessons;
    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;
    private final ProgressService progress;
    private final FeynmanService feynman;
    private final CoachMemory memory;
    private final ProposalService proposals;
    private final ObjectMapper mapper;

    public CoachTools(LessonRepository lessons, ExerciseRepository exercises, SubmissionRepository submissions,
                      ProgressService progress, FeynmanService feynman, CoachMemory memory,
                      ProposalService proposals, ObjectMapper mapper) {
        this.lessons = lessons;
        this.exercises = exercises;
        this.submissions = submissions;
        this.progress = progress;
        this.feynman = feynman;
        this.memory = memory;
        this.proposals = proposals;
        this.mapper = mapper;
    }

    /** Strumenti per un singolo turno: lo stesso argomento e lo stesso limite di proposte. */
    public CoachLoop.Tools forTurn(Long topicId) {
        AtomicInteger proposalsLeft = new AtomicInteger(MAX_PROPOSALS_PER_TURN);
        return (name, arguments) -> execute(name, arguments, topicId, proposalsLeft);
    }

    String execute(String name, Map<String, Object> arguments, Long topicId, AtomicInteger proposalsLeft) {
        log.info("Coach tool {} {}", name, arguments);
        try {
            Object result = switch (name) {
                case "getLesson" -> lesson(id(arguments, "lessonId"));
                case "getExercise" -> exercise(id(arguments, "exerciseId"));
                case "getLastSubmissions" -> lastSubmissions(id(arguments, "exerciseId"));
                case "getTopicProgress" -> progress.topicProgress(id(arguments, "topicId"));
                case "getFeynmanHistory" -> feynman.topicHistory(id(arguments, "topicId"));
                case "getLearnerMemory" -> memoryNotes(arguments);
                case "proposeExercise" -> proposeExercise(arguments, topicId, proposalsLeft);
                case "proposeLessonEdit" -> proposeLessonEdit(arguments, topicId, proposalsLeft);
                case "proposeProgressUpdate" -> proposeProgressUpdate(arguments, topicId, proposalsLeft);
                default -> Map.of("error", "Tool sconosciuto: " + name);
            };
            return CoachContext.clip(mapper.writeValueAsString(result), CoachContext.TOOL_RESULT_CHARS);
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        } catch (RuntimeException e) {
            return error("Dato non disponibile per questo tool");
        }
    }

    private String error(String message) {
        return mapper.writeValueAsString(Map.of("error", message));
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

    // ---------- Proposte: scrivono solo in ai_proposal ----------

    private ProposalAck proposeExercise(Map<String, Object> a, Long topicId, AtomicInteger left) {
        takeProposalSlot(left);
        ExerciseRequest request = new ExerciseRequest(text(a, "title"), text(a, "statement"),
                text(a, "starterCode"), tests(a), null);
        return ack(proposals.proposeExercise(topicId, request, text(a, "reason")));
    }

    private ProposalAck proposeLessonEdit(Map<String, Object> a, Long topicId, AtomicInteger left) {
        takeProposalSlot(left);
        return ack(proposals.proposeLessonEdit(topicId, id(a, "lessonId"), text(a, "title"),
                text(a, "content"), text(a, "reason")));
    }

    private ProposalAck proposeProgressUpdate(Map<String, Object> a, Long topicId, AtomicInteger left) {
        takeProposalSlot(left);
        return ack(proposals.proposeMastered(topicId, text(a, "reason")));
    }

    /** Ogni tentativo consuma un posto, anche se poi la validazione lo respinge: il limite resta reale. */
    private static void takeProposalSlot(AtomicInteger left) {
        if (left.getAndDecrement() <= 0) {
            left.incrementAndGet();
            throw new IllegalArgumentException("Limite raggiunto: al massimo " + MAX_PROPOSALS_PER_TURN
                    + " proposte per risposta");
        }
    }

    private static ProposalAck ack(ProposalResponse proposal) {
        return new ProposalAck(proposal.id(), proposal.status().name(),
                "Proposta inviata: resta in attesa dell'approvazione dell'admin. Non è ancora stata applicata.");
    }

    private static List<TestCaseDto> tests(Map<String, Object> a) {
        Object raw = a.get("tests");
        if (!(raw instanceof List<?> items) || items.isEmpty()) {
            throw new IllegalArgumentException("Serve almeno un caso di test in «tests»");
        }
        List<TestCaseDto> tests = new ArrayList<>();
        for (Object item : items) {
            if (!(item instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("Ogni caso di test deve essere un oggetto con stdin ed expectedOutput");
            }
            tests.add(new TestCaseDto(asText(map.get("stdin")), asText(map.get("expectedOutput"))));
        }
        return tests;
    }

    private static String text(Map<String, Object> a, String key) {
        return asText(a.get(key));
    }

    private static String asText(Object value) {
        return value == null ? null : String.valueOf(value);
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
        return function(name, description,
                Map.of(param, Map.of("type", "integer", "description", paramDescription)),
                required ? List.of(param) : List.of());
    }

    private static Map<String, Object> proposeTool(String name, String description, Map<String, Object> properties,
                                                   List<String> required) {
        return function(name, description, properties, required);
    }

    private static Map<String, Object> function(String name, String description, Map<String, Object> properties,
                                                List<String> required) {
        return Map.of(
                "type", "function",
                "function", Map.of(
                        "name", name,
                        "description", description,
                        "parameters", Map.of(
                                "type", "object",
                                "properties", properties,
                                "required", required)));
    }

    record LessonView(String title, String content) {
    }

    record ExerciseView(String title, String statement, String starterCode) {
    }

    record SubmissionView(String status, Integer passed, Integer total, Instant createdAt, String code) {
    }

    record ProposalAck(Long id, String status, String message) {
    }
}
