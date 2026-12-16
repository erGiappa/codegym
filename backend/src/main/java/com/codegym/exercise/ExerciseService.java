package com.codegym.exercise;

import static com.codegym.exercise.ExerciseDtos.CaseResult;
import static com.codegym.exercise.ExerciseDtos.DraftRequest;
import static com.codegym.exercise.ExerciseDtos.ExerciseRequest;
import static com.codegym.exercise.ExerciseDtos.ExerciseResponse;
import static com.codegym.exercise.ExerciseDtos.ExerciseSummary;
import static com.codegym.exercise.ExerciseDtos.RunResponse;
import static com.codegym.exercise.ExerciseDtos.SubmissionSummary;
import static com.codegym.exercise.ExerciseDtos.TestCaseDto;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.codegym.catalog.CatalogService;
import com.codegym.catalog.NotFoundException;
import com.codegym.progress.ProgressService;
import com.codegym.sandbox.CodeExecutor;
import com.codegym.sandbox.ExecutionResult;

/**
 * Esercizi: CRUD, bozze autosalvate ed esecuzione dei test.
 * `run` non è transazionale: la compilazione e i test durano fino a due minuti e non devono
 * tenere aperta una connessione al database.
 */
@Service
public class ExerciseService {

    static final String DRAFT = "DRAFT";

    enum SubmissionStatus { COMPILE_ERROR, PASSED, FAILED }

    enum CaseStatus { PASSED, WRONG_OUTPUT, TIMEOUT, RUNTIME_ERROR, OUTPUT_TOO_LONG }

    private final ExerciseRepository exercises;
    private final SubmissionRepository submissions;
    private final CatalogService catalog;
    private final CodeExecutor executor;
    private final ProgressService progress;

    public ExerciseService(ExerciseRepository exercises, SubmissionRepository submissions,
                           CatalogService catalog, CodeExecutor executor, ProgressService progress) {
        this.exercises = exercises;
        this.submissions = submissions;
        this.catalog = catalog;
        this.executor = executor;
        this.progress = progress;
    }

    // ---------- CRUD ----------

    @Transactional(readOnly = true)
    public List<ExerciseSummary> list(Long topicId) {
        catalog.topicPath(topicId);
        return exercises.findByTopicIdOrderByIdAsc(topicId).stream()
                .map(e -> new ExerciseSummary(e.getId(), e.getTitle(), e.getVersion())).toList();
    }

    @Transactional(readOnly = true)
    public ExerciseResponse get(Long id) {
        Exercise e = find(id);
        return toResponse(e, draftOf(id));
    }

    @Transactional
    public ExerciseResponse create(Long topicId, ExerciseRequest req) {
        catalog.topicPath(topicId);
        Exercise e = new Exercise();
        e.setTopicId(topicId);
        apply(e, req);
        ExerciseResponse created = toResponse(exercises.saveAndFlush(e), null);
        progress.refresh(topicId);
        return created;
    }

    @Transactional
    public ExerciseResponse update(Long id, ExerciseRequest req) {
        Exercise e = find(id);
        e.checkVersion(req.version());
        apply(e, req);
        return toResponse(exercises.saveAndFlush(e), draftOf(id));
    }

    @Transactional
    public void delete(Long id) {
        Exercise e = find(id);
        exercises.delete(e);
        exercises.flush();
        progress.refresh(e.getTopicId());
    }

    /** Elimina bozza e tentativi dell'esercizio, poi ricalcola i progressi dell'argomento. */
    @Transactional
    public void resetHistory(Long id) {
        Exercise e = find(id);
        submissions.deleteAllByExerciseId(id);
        progress.refresh(e.getTopicId());
    }

    // ---------- Bozze ----------

    @Transactional
    public void saveDraft(Long exerciseId, String code) {
        find(exerciseId);
        Submission draft = submissions.findFirstByExerciseIdAndStatusOrderByIdDesc(exerciseId, DRAFT)
                .orElseGet(Submission::new);
        draft.setExerciseId(exerciseId);
        draft.setStatus(DRAFT);
        draft.setCode(code == null ? "" : code);
        submissions.save(draft);
    }

    // ---------- Esecuzione ----------

    /**
     * Esegue il codice sui test. Con {@code record} = true la esecuzione viene salvata come submission e
     * aggiorna i progressi; con false (test dell'admin) il risultato torna all'utente ma non lascia traccia.
     */
    public RunResponse run(Long exerciseId, String code, boolean record) {
        Exercise e = find(exerciseId);
        List<TestCase> tests = e.getTests();
        List<String> stdins = tests.stream().map(TestCase::getStdin).toList();

        ExecutionResult result = executor.execute(code, stdins);

        List<CaseResult> cases = new ArrayList<>();
        int passed = 0;
        SubmissionStatus overall;
        if (!result.compiled()) {
            overall = SubmissionStatus.COMPILE_ERROR;
        } else {
            for (int i = 0; i < tests.size(); i++) {
                TestCase t = tests.get(i);
                ExecutionResult.CaseOutput o = result.cases().get(i);
                CaseStatus status = evaluate(o, t.getExpectedOutput());
                if (status == CaseStatus.PASSED) {
                    passed++;
                }
                cases.add(new CaseResult(i + 1, status.name(), t.getStdin(), t.getExpectedOutput(),
                        o.output(), o.truncated()));
            }
            overall = passed == tests.size() ? SubmissionStatus.PASSED : SubmissionStatus.FAILED;
        }

        Long submissionId = null;
        if (record) {
            Submission s = new Submission();
            s.setExerciseId(exerciseId);
            s.setCode(code);
            s.setStatus(overall.name());
            s.setPassedCount(passed);
            s.setTotalCount(tests.size());
            submissionId = submissions.save(s).getId();
            progress.refresh(e.getTopicId());
        }

        return new RunResponse(submissionId, overall.name(), result.compileOutput(), passed, tests.size(), cases);
    }

    @Transactional(readOnly = true)
    public List<SubmissionSummary> history(Long exerciseId) {
        find(exerciseId);
        return submissions.findTop20ByExerciseIdAndStatusNotOrderByIdDesc(exerciseId, DRAFT).stream()
                .map(s -> new SubmissionSummary(s.getId(), s.getStatus(), s.getPassedCount(), s.getTotalCount(),
                        s.getCreatedAt()))
                .toList();
    }

    static CaseStatus evaluate(ExecutionResult.CaseOutput o, String expected) {
        if (o.timedOut()) {
            return CaseStatus.TIMEOUT;
        }
        if (o.truncated()) {
            return CaseStatus.OUTPUT_TOO_LONG;
        }
        if (o.exitCode() != 0) {
            return CaseStatus.RUNTIME_ERROR;
        }
        return normalize(o.output()).equals(normalize(expected)) ? CaseStatus.PASSED : CaseStatus.WRONG_OUTPUT;
    }

    /** Confronto tollerante a fine riga, spazi finali e newline finali. */
    static String normalize(String text) {
        String unified = text.replace("\r\n", "\n").replace('\r', '\n');
        StringBuilder sb = new StringBuilder();
        for (String line : unified.split("\n", -1)) {
            sb.append(line.stripTrailing()).append('\n');
        }
        return sb.toString().stripTrailing();
    }

    // ---------- Supporto ----------

    private Exercise find(Long id) {
        return exercises.findById(id).orElseThrow(() -> new NotFoundException("Esercizio", id));
    }

    private String draftOf(Long exerciseId) {
        return submissions.findFirstByExerciseIdAndStatusOrderByIdDesc(exerciseId, DRAFT)
                .map(Submission::getCode).orElse(null);
    }

    private void apply(Exercise e, ExerciseRequest req) {
        e.setTitle(req.title().strip());
        e.setStatement(req.statement() == null ? "" : req.statement().strip());
        e.setStarterCode(req.starterCode() == null ? "" : req.starterCode());
        e.getTests().clear();
        int position = 1;
        for (TestCaseDto t : req.tests()) {
            e.getTests().add(new TestCase(position++,
                    t.stdin() == null ? "" : t.stdin(),
                    t.expectedOutput() == null ? "" : t.expectedOutput()));
        }
    }

    private ExerciseResponse toResponse(Exercise e, String draftCode) {
        List<TestCaseDto> tests = e.getTests().stream()
                .map(t -> new TestCaseDto(t.getStdin(), t.getExpectedOutput())).toList();
        return new ExerciseResponse(e.getId(), e.getTopicId(), e.getTitle(), e.getStatement(), e.getStarterCode(),
                e.getVersion(), tests, draftCode, catalog.topicPath(e.getTopicId()));
    }
}
