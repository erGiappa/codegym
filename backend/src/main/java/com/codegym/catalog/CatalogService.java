package com.codegym.catalog;

import static com.codegym.catalog.CatalogDtos.ContainerRequest;
import static com.codegym.catalog.CatalogDtos.ContainerResponse;
import static com.codegym.catalog.CatalogDtos.Crumb;
import static com.codegym.catalog.CatalogDtos.LessonRequest;
import static com.codegym.catalog.CatalogDtos.LessonResponse;

import java.util.List;
import java.util.stream.Stream;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Logica del catalogo. Le modifiche richiedono la `version` letta dal client: se non coincide con
 * quella attuale (o cambia durante la transazione) si risponde 409 invece di sovrascrivere.
 */
@Service
@Transactional
public class CatalogService {

    private final SubjectRepository subjects;
    private final LearningModuleRepository modules;
    private final TopicRepository topics;
    private final LessonRepository lessons;

    public CatalogService(SubjectRepository subjects, LearningModuleRepository modules,
                          TopicRepository topics, LessonRepository lessons) {
        this.subjects = subjects;
        this.modules = modules;
        this.topics = topics;
        this.lessons = lessons;
    }

    // ---------- Materie ----------

    @Transactional(readOnly = true)
    public List<ContainerResponse> listSubjects() {
        return subjects.findAllByOrderByIdAsc().stream().map(s -> toDto(s, null, null)).toList();
    }

    @Transactional(readOnly = true)
    public ContainerResponse getSubject(Long id) {
        return toDto(findSubject(id), null, null);
    }

    public ContainerResponse createSubject(ContainerRequest req) {
        Subject s = new Subject();
        s.setTitle(req.title().strip());
        s.setDescription(clean(req.description()));
        return toDto(subjects.saveAndFlush(s), null, null);
    }

    public ContainerResponse updateSubject(Long id, ContainerRequest req) {
        Subject s = findSubject(id);
        checkVersion(s, req.version());
        s.setTitle(req.title().strip());
        s.setDescription(clean(req.description()));
        return toDto(subjects.saveAndFlush(s), null, null);
    }

    public void deleteSubject(Long id) {
        subjects.delete(findSubject(id));
        subjects.flush();
    }

    // ---------- Moduli ----------

    @Transactional(readOnly = true)
    public List<ContainerResponse> listModules(Long subjectId) {
        findSubject(subjectId);
        return modules.findBySubjectIdOrderByIdAsc(subjectId).stream()
                .map(m -> withoutCrumbs(toDto(m, subjectCrumbs(m)))).toList();
    }

    @Transactional(readOnly = true)
    public ContainerResponse getModule(Long id) {
        LearningModule m = findModule(id);
        return toDto(m, subjectCrumbs(m));
    }

    public ContainerResponse createModule(Long subjectId, ContainerRequest req) {
        findSubject(subjectId);
        LearningModule m = new LearningModule();
        m.setSubjectId(subjectId);
        m.setTitle(req.title().strip());
        m.setDescription(clean(req.description()));
        m = modules.saveAndFlush(m);
        return toDto(m, subjectCrumbs(m));
    }

    public ContainerResponse updateModule(Long id, ContainerRequest req) {
        LearningModule m = findModule(id);
        checkVersion(m, req.version());
        m.setTitle(req.title().strip());
        m.setDescription(clean(req.description()));
        m = modules.saveAndFlush(m);
        return toDto(m, subjectCrumbs(m));
    }

    public void deleteModule(Long id) {
        modules.delete(findModule(id));
        modules.flush();
    }

    // ---------- Argomenti ----------

    @Transactional(readOnly = true)
    public List<ContainerResponse> listTopics(Long moduleId) {
        findModule(moduleId);
        return topics.findByModuleIdOrderByIdAsc(moduleId).stream()
                .map(t -> withoutCrumbs(toDto(t, List.of()))).toList();
    }

    @Transactional(readOnly = true)
    public ContainerResponse getTopic(Long id) {
        Topic t = findTopic(id);
        return toDto(t, moduleCrumbs(t));
    }

    public ContainerResponse createTopic(Long moduleId, ContainerRequest req) {
        findModule(moduleId);
        Topic t = new Topic();
        t.setModuleId(moduleId);
        t.setTitle(req.title().strip());
        t.setDescription(clean(req.description()));
        t = topics.saveAndFlush(t);
        return toDto(t, moduleCrumbs(t));
    }

    public ContainerResponse updateTopic(Long id, ContainerRequest req) {
        Topic t = findTopic(id);
        checkVersion(t, req.version());
        t.setTitle(req.title().strip());
        t.setDescription(clean(req.description()));
        t = topics.saveAndFlush(t);
        return toDto(t, moduleCrumbs(t));
    }

    public void deleteTopic(Long id) {
        topics.delete(findTopic(id));
        topics.flush();
    }

    // ---------- Lezioni ----------

    @Transactional(readOnly = true)
    public List<LessonResponse> listLessons(Long topicId) {
        findTopic(topicId);
        return lessons.findByTopicIdOrderByIdAsc(topicId).stream()
                .map(l -> new LessonResponse(l.getId(), l.getTopicId(), l.getTitle(), l.getContent(), l.getVersion(), null))
                .toList();
    }

    @Transactional(readOnly = true)
    public LessonResponse getLesson(Long id) {
        Lesson l = findLesson(id);
        return toDto(l, topicCrumbs(l));
    }

    public LessonResponse createLesson(Long topicId, LessonRequest req) {
        findTopic(topicId);
        Lesson l = new Lesson();
        l.setTopicId(topicId);
        l.setTitle(req.title().strip());
        l.setContent(clean(req.content()));
        l = lessons.saveAndFlush(l);
        return toDto(l, topicCrumbs(l));
    }

    public LessonResponse updateLesson(Long id, LessonRequest req) {
        Lesson l = findLesson(id);
        checkVersion(l, req.version());
        l.setTitle(req.title().strip());
        l.setContent(clean(req.content()));
        l = lessons.saveAndFlush(l);
        return toDto(l, topicCrumbs(l));
    }

    public void deleteLesson(Long id) {
        lessons.delete(findLesson(id));
        lessons.flush();
    }

    // ---------- Supporto ----------

    private Subject findSubject(Long id) {
        return subjects.findById(id).orElseThrow(() -> new NotFoundException("Materia", id));
    }

    private LearningModule findModule(Long id) {
        return modules.findById(id).orElseThrow(() -> new NotFoundException("Modulo", id));
    }

    private Topic findTopic(Long id) {
        return topics.findById(id).orElseThrow(() -> new NotFoundException("Argomento", id));
    }

    private Lesson findLesson(Long id) {
        return lessons.findById(id).orElseThrow(() -> new NotFoundException("Lezione", id));
    }

    private static void checkVersion(CatalogEntity entity, Long clientVersion) {
        if (clientVersion == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il campo version è obbligatorio");
        }
        if (!clientVersion.equals(entity.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(entity.getClass(), entity.getId());
        }
    }

    private static String clean(String text) {
        return text == null ? "" : text.strip();
    }

    private List<Crumb> subjectCrumbs(LearningModule m) {
        return List.of(crumb("subject", findSubject(m.getSubjectId())));
    }

    private List<Crumb> moduleCrumbs(Topic t) {
        LearningModule m = findModule(t.getModuleId());
        return List.of(crumb("subject", findSubject(m.getSubjectId())), crumb("module", m));
    }

    private List<Crumb> topicCrumbs(Lesson l) {
        Topic t = findTopic(l.getTopicId());
        return Stream.concat(moduleCrumbs(t).stream(), Stream.of(crumb("topic", t))).toList();
    }

    private static Crumb crumb(String kind, CatalogEntity e) {
        return new Crumb(kind, e.getId(), e.getTitle());
    }

    private ContainerResponse withoutCrumbs(ContainerResponse r) {
        return new ContainerResponse(r.id(), r.parentId(), r.title(), r.description(), r.version(), null);
    }

    private static ContainerResponse toDto(Subject s, Long parentId, List<Crumb> crumbs) {
        return new ContainerResponse(s.getId(), parentId, s.getTitle(), s.getDescription(), s.getVersion(), crumbs);
    }

    private static ContainerResponse toDto(LearningModule m, List<Crumb> crumbs) {
        return new ContainerResponse(m.getId(), m.getSubjectId(), m.getTitle(), m.getDescription(), m.getVersion(), crumbs);
    }

    private static ContainerResponse toDto(Topic t, List<Crumb> crumbs) {
        return new ContainerResponse(t.getId(), t.getModuleId(), t.getTitle(), t.getDescription(), t.getVersion(), crumbs);
    }

    private static LessonResponse toDto(Lesson l, List<Crumb> crumbs) {
        return new LessonResponse(l.getId(), l.getTopicId(), l.getTitle(), l.getContent(), l.getVersion(), crumbs);
    }
}
