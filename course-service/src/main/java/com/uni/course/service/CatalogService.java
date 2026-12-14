package com.uni.course.service;

import com.uni.course.aop.Audited;
import com.uni.course.aop.LogExecutionTime;
import com.uni.course.common.ApiException;
import com.uni.course.dto.Dtos.*;
import com.uni.course.model.*;
import com.uni.course.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/** Study systems, majors, courses, prerequisite graph. */
@Service
public class CatalogService {
    private final StudySystemRepository systems;
    private final MajorRepository majors;
    private final CourseRepository courses;
    private final PrerequisiteRepository prereqs;
    private final CurriculumItemRepository items;

    public CatalogService(StudySystemRepository systems, MajorRepository majors, CourseRepository courses,
                          PrerequisiteRepository prereqs, CurriculumItemRepository items) {
        this.systems = systems;
        this.majors = majors;
        this.courses = courses;
        this.prereqs = prereqs;
        this.items = items;
    }

    // ---- study systems ------------------------------------------------------------------
    public List<StudySystemResponse> listSystems() {
        return systems.findAll().stream().map(s -> new StudySystemResponse(s.getId(), s.getCode(), s.getSpecializationLevel())).toList();
    }

    @Audited("update-study-system")
    @Transactional
    public StudySystemResponse updateSystem(Long id, StudySystemRequest r) {
        StudySystem s = systems.findById(id).orElseThrow(() -> ApiException.notFound("Study system not found"));
        s.setSpecializationLevel(r.specializationLevel());
        systems.save(s);
        return new StudySystemResponse(s.getId(), s.getCode(), s.getSpecializationLevel());
    }

    // ---- majors -------------------------------------------------------------------------
    public List<MajorResponse> listMajors(boolean onlyActive) {
        return (onlyActive ? majors.findByActiveTrue() : majors.findAll()).stream().map(this::toDto).toList();
    }

    public MajorResponse getMajor(Long id) { return toDto(findMajor(id)); }

    @Audited("create-major")
    @Transactional
    public MajorResponse createMajor(MajorRequest r) {
        if (majors.existsByCode(r.code())) throw ApiException.conflict("Major code already exists");
        Major m = new Major();
        m.setCode(r.code());
        m.setName(r.name());
        return toDto(majors.save(m));
    }

    @Audited("update-major")
    @Transactional
    public MajorResponse updateMajor(Long id, MajorRequest r) {
        Major m = findMajor(id);
        if (!m.getCode().equals(r.code()) && majors.existsByCode(r.code())) throw ApiException.conflict("Major code already exists");
        m.setCode(r.code());
        m.setName(r.name());
        return toDto(majors.save(m));
    }

    /** Safe deactivation: a major still used in the curriculum cannot be removed. */
    @Audited("deactivate-major")
    @Transactional
    public void deactivateMajor(Long id) {
        Major m = findMajor(id);
        if (!items.findByMajorId(id).isEmpty()) {
            throw ApiException.conflict("Major is used by curriculum items; remove them before deactivating");
        }
        m.setActive(false);
        majors.save(m);
    }

    // ---- courses ------------------------------------------------------------------------
    public List<CourseResponse> listCourses(boolean onlyActive) {
        return (onlyActive ? courses.findByActiveTrue() : courses.findAll()).stream().map(this::toDto).toList();
    }

    public CourseResponse getCourse(Long id) { return toDto(findCourse(id)); }

    @Audited("create-course")
    @Transactional
    public CourseResponse createCourse(CourseRequest r) {
        if (courses.existsByCode(r.code())) throw ApiException.conflict("Course code already exists");
        Course c = new Course();
        c.setCode(r.code());
        c.setName(r.name());
        c.setCredits(r.credits());
        return toDto(courses.save(c));
    }

    @Audited("update-course")
    @Transactional
    public CourseResponse updateCourse(Long id, CourseRequest r) {
        Course c = findCourse(id);
        if (!c.getCode().equals(r.code()) && courses.existsByCode(r.code())) throw ApiException.conflict("Course code already exists");
        c.setCode(r.code());
        c.setName(r.name());
        c.setCredits(r.credits());
        return toDto(courses.save(c));
    }

    /** Safe deactivation: a course that is a prerequisite of an active course cannot be deactivated. */
    @Audited("deactivate-course")
    @Transactional
    public void deactivateCourse(Long id) {
        Course c = findCourse(id);
        for (Prerequisite p : prereqs.findByPrerequisiteId(id)) {
            Course dependent = courses.findById(p.getCourseId()).orElse(null);
            if (dependent != null && dependent.isActive()) {
                throw ApiException.conflict("Course is a prerequisite of active course " + dependent.getCode());
            }
        }
        c.setActive(false);
        courses.save(c);
    }

    // ---- prerequisite graph -------------------------------------------------------------
    public List<Long> prerequisitesOf(Long courseId) {
        findCourse(courseId);
        return prereqs.findByCourseId(courseId).stream().map(Prerequisite::getPrerequisiteId).toList();
    }

    public List<PrerequisiteEdge> allEdges() {
        return prereqs.findAll().stream().map(p -> new PrerequisiteEdge(p.getCourseId(), p.getPrerequisiteId())).toList();
    }

    /** Replace the prerequisite list of a course. Rejects self-reference and cycles (A needs B needs A). */
    @Audited("set-prerequisites")
    @LogExecutionTime
    @Transactional
    public List<Long> setPrerequisites(Long courseId, List<Long> ids) {
        findCourse(courseId);
        Set<Long> unique = new LinkedHashSet<>(ids);
        for (Long pid : unique) {
            if (pid.equals(courseId)) throw ApiException.badRequest("A course cannot be its own prerequisite");
            findCourse(pid);
        }
        // Build the graph as it would be after the change, then check whether courseId is reachable from itself.
        Map<Long, Set<Long>> graph = new HashMap<>();
        for (Prerequisite p : prereqs.findAll()) {
            if (!p.getCourseId().equals(courseId)) graph.computeIfAbsent(p.getCourseId(), k -> new HashSet<>()).add(p.getPrerequisiteId());
        }
        graph.put(courseId, unique);
        if (hasCycleFrom(courseId, graph)) {
            throw ApiException.conflict("Prerequisite cycle detected: the change would make a course require itself");
        }
        prereqs.deleteByCourseId(courseId);
        prereqs.flush();
        for (Long pid : unique) {
            Prerequisite p = new Prerequisite();
            p.setCourseId(courseId);
            p.setPrerequisiteId(pid);
            prereqs.save(p);
        }
        return new ArrayList<>(unique);
    }

    private boolean hasCycleFrom(Long start, Map<Long, Set<Long>> graph) {
        Deque<Long> stack = new ArrayDeque<>(graph.getOrDefault(start, Set.of()));
        Set<Long> seen = new HashSet<>();
        while (!stack.isEmpty()) {
            Long cur = stack.pop();
            if (cur.equals(start)) return true;
            if (seen.add(cur)) stack.addAll(graph.getOrDefault(cur, Set.of()));
        }
        return false;
    }

    // ---- helpers ------------------------------------------------------------------------
    private Major findMajor(Long id) { return majors.findById(id).orElseThrow(() -> ApiException.notFound("Major " + id + " not found")); }
    private Course findCourse(Long id) { return courses.findById(id).orElseThrow(() -> ApiException.notFound("Course " + id + " not found")); }
    private MajorResponse toDto(Major m) {
        String studySystem = switch (m.getCode().strip().toUpperCase(Locale.ROOT)) {
            case "SWE", "ME" -> "CREDIT";
            case "CS", "IT", "IS", "AI" -> "MAINSTREAM";
            default -> null;
        };
        return new MajorResponse(m.getId(), m.getCode(), m.getName(), m.isActive(), studySystem);
    }
    private CourseResponse toDto(Course c) { return new CourseResponse(c.getId(), c.getCode(), c.getName(), c.getCredits(), c.isActive()); }
}
