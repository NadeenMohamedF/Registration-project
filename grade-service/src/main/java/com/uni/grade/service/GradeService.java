package com.uni.grade.service;

import com.uni.grade.aop.Audited;
import com.uni.grade.aop.LogExecutionTime;
import com.uni.grade.client.RegistrationClient;
import com.uni.grade.client.UserClient;
import com.uni.grade.common.ApiException;
import com.uni.grade.dto.Dtos.*;
import com.uni.grade.model.*;
import com.uni.grade.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class GradeService {
    private final GradeRecordRepository grades;
    private final TermPublicationRepository publications;
    private final RegistrationClient registration;
    private final UserClient users;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final int hoursPerLevel;
    private final int passScore;
    private final double warningGpa;

    public GradeService(GradeRecordRepository grades, TermPublicationRepository publications,
                        RegistrationClient registration, UserClient users,
                        JdbcTemplate jdbc, TransactionTemplate transactions,
                        @Value("${grade.hours-per-level}") int hoursPerLevel,
                        @Value("${grade.pass-score}") int passScore,
                        @Value("${grade.warning-gpa}") double warningGpa) {
        this.grades = grades;
        this.publications = publications;
        this.registration = registration;
        this.users = users;
        this.jdbc = jdbc;
        this.transactions = transactions;
        this.hoursPerLevel = hoursPerLevel;
        this.passScore = passScore;
        this.warningGpa = warningGpa;
    }

    public static String letter(int s) {
        if (s >= 93) return "A";
        if (s >= 90) return "A-";
        if (s >= 87) return "B+";
        if (s >= 83) return "B";
        if (s >= 80) return "B-";
        if (s >= 77) return "C+";
        if (s >= 73) return "C";
        if (s >= 70) return "C-";
        if (s >= 67) return "D+";
        if (s >= 60) return "D";
        return "F";
    }

    public static double points(int s) {
        if (s >= 93) return 4.0;
        if (s >= 90) return 3.7;
        if (s >= 87) return 3.3;
        if (s >= 83) return 3.0;
        if (s >= 80) return 2.7;
        if (s >= 77) return 2.3;
        if (s >= 73) return 2.0;
        if (s >= 70) return 1.7;
        if (s >= 67) return 1.3;
        if (s >= 60) return 1.0;
        return 0.0;
    }

    @Audited("enter-grade")
    @LogExecutionTime
    @Transactional
    public GradeResponse enter(GradeRequest r, Long adminId) {
        lockGradeWrites();
        assertNotPublished(r.termId());
        Map<String, RegistrationClient.EnrollmentView> enrolled = enrolledMap(r.termId());
        return toDto(save(r.studentId(), r.courseId(), r.termId(), r.score(), adminId, enrolled));
    }

    @Audited("bulk-enter-grades")
    @LogExecutionTime
    @Transactional
    public List<GradeResponse> bulk(BulkRequest r, Long adminId) {
        lockGradeWrites();
        assertNotPublished(r.termId());
        Map<String, RegistrationClient.EnrollmentView> enrolled = enrolledMap(r.termId());
        List<String> problems = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < r.entries().size(); i++) {
            BulkEntry e = r.entries().get(i);
            String key = e.studentId() + ":" + e.courseId();
            if (!enrolled.containsKey(key)) problems.add("entry " + i + ": student " + e.studentId() + " is not enrolled in course " + e.courseId());
            if (!seen.add(key)) problems.add("entry " + i + ": duplicate student/course pair");
        }
        if (!problems.isEmpty()) {
            throw ApiException.conflict("Bulk entry rejected, nothing saved. " + String.join("; ", problems.subList(0, Math.min(5, problems.size()))));
        }
        List<GradeResponse> out = new ArrayList<>();
        for (BulkEntry e : r.entries()) out.add(toDto(save(e.studentId(), e.courseId(), r.termId(), e.score(), adminId, enrolled)));
        return out;
    }

    private GradeRecord save(Long studentId, Long courseId, Long termId, int score, Long adminId,
                             Map<String, RegistrationClient.EnrollmentView> enrolled) {
        RegistrationClient.EnrollmentView en = enrolled.get(studentId + ":" + courseId);
        if (en == null) throw ApiException.conflict("Student " + studentId + " is not enrolled in course " + courseId + " in this term");
        GradeRecord g = grades.findByStudentIdAndCourseIdAndTermId(studentId, courseId, termId).orElseGet(() -> {
            GradeRecord n = new GradeRecord();
            n.setStudentId(studentId);
            n.setCourseId(courseId);
            n.setTermId(termId);
            // retake: attempt number = number of earlier attempts + 1
            n.setAttemptNo(grades.findByStudentIdAndCourseId(studentId, courseId).size() + 1);
            return n;
        });
        g.setCredits(en.credits());
        apply(g, score);
        g.setEnteredBy(adminId);
        g.setUpdatedAt(LocalDateTime.now());
        return grades.save(g);
    }

    private void apply(GradeRecord g, int score) {
        g.setScore(score);
        g.setLetter(letter(score));
        g.setPoints(points(score));
        g.setPassed(score >= passScore);
    }

    private Map<String, RegistrationClient.EnrollmentView> enrolledMap(Long termId) {
        Map<String, RegistrationClient.EnrollmentView> map = new HashMap<>();
        registration.enrollments(termId, "ENROLLED").forEach(e -> map.put(e.studentId() + ":" + e.courseId(), e));
        return map;
    }

    private void lockGradeWrites() {
        jdbc.update("insert into grade_write_lock (id) values (1) on conflict do nothing");
        jdbc.queryForObject("select id from grade_write_lock where id = 1 for update", Integer.class);
    }

    private void assertNotPublished(Long termId) {
        publications.findById(termId).ifPresent(publication -> {
            String message = publication.isPending() ? "Publication is in progress; retry publishing the term"
                    : "Term already published; use the correction endpoint";
            throw ApiException.conflict(message);
        });
    }

    @Audited("publish-term")
    @LogExecutionTime
    public PublishResponse publish(Long termId, Long adminId) {
        transactions.executeWithoutResult(tx -> preparePublication(termId, adminId));
        return transactions.execute(tx -> finishPublication(termId));
    }

    private void preparePublication(Long termId, Long adminId) {
        lockGradeWrites();
        Optional<TermPublication> previous = publications.findById(termId);
        if (previous.isPresent() && previous.get().isPending()) return;
        if (previous.isPresent()) throw ApiException.conflict("This term was already published");
        if (publications.existsByPendingTrue()) {
            throw ApiException.conflict("Retry publishing the pending term before publishing another");
        }
        List<RegistrationClient.EnrollmentView> enrolled = registration.enrollments(termId, "ENROLLED");
        if (enrolled.isEmpty()) throw ApiException.conflict("No enrolled students in this term");
        Set<String> graded = grades.findByTermId(termId).stream().map(g -> g.getStudentId() + ":" + g.getCourseId()).collect(Collectors.toSet());
        long missing = enrolled.stream().filter(e -> !graded.contains(e.studentId() + ":" + e.courseId())).count();
        if (missing > 0) {
            throw ApiException.conflict(missing + " of " + enrolled.size() + " enrollments have no grade yet");
        }
        TermPublication publication = new TermPublication();
        publication.setTermId(termId);
        publication.setPublishedBy(adminId);
        publication.setPending(true);
        publication.setStandingBatchId(UUID.randomUUID());
        publication.setGradeCount(graded.size());
        enrolled.stream().map(RegistrationClient.EnrollmentView::studentId).forEach(publication.getStudentIds()::add);
        publications.save(publication);
    }

    private PublishResponse finishPublication(Long termId) {
        lockGradeWrites();
        TermPublication publication = publications.findById(termId).orElseThrow();
        if (!publication.isPending()) throw ApiException.conflict("This term was already published");
        Set<Long> visibleTerms = publishedTermIds();
        visibleTerms.add(termId);
        List<UserClient.StandingUpdate> updates = publication.getStudentIds().stream().sorted()
                .map(id -> new UserClient.StandingUpdate(id, calculateStanding(countedRecords(id, visibleTerms))))
                .toList();

        // The user service applies the whole batch once, even when a response was lost.
        users.publishStanding(publication.getStandingBatchId(), new UserClient.StandingBatch(updates));
        publication.setPending(false);
        publication.setPublishedAt(LocalDateTime.now());
        publication.getStudentIds().clear();
        return new PublishResponse(termId, updates.size(), publication.getGradeCount());
    }


    private List<GradeRecord> countedRecords(Long studentId) {
        return countedRecords(studentId, publishedTermIds());
    }

    private Set<Long> publishedTermIds() {
        return publications.findAllByPendingFalse().stream().map(TermPublication::getTermId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    private List<GradeRecord> countedRecords(Long studentId, Set<Long> published) {
        Map<Long, GradeRecord> latest = new HashMap<>();
        for (GradeRecord g : grades.findByStudentId(studentId)) {
            if (!published.contains(g.getTermId())) continue;
            latest.merge(g.getCourseId(), g, (a, b) -> a.getAttemptNo() >= b.getAttemptNo() ? a : b);
        }
        return new ArrayList<>(latest.values());
    }

    private static double gpaOf(List<GradeRecord> list) {
        double pts = 0;
        int credits = 0;
        for (GradeRecord g : list) {
            pts += g.getPoints() * g.getCredits();
            credits += g.getCredits();
        }
        return credits == 0 ? 0.0 : Math.round(pts / credits * 100.0) / 100.0;
    }

    private UserClient.Standing calculateStanding(List<GradeRecord> counted) {
        double gpa = gpaOf(counted);
        int hours = counted.stream().filter(GradeRecord::isPassed).mapToInt(GradeRecord::getCredits).sum();
        int level = Math.min(4, hours / hoursPerLevel + 1);
        boolean totalCredits = counted.stream().mapToInt(GradeRecord::getCredits).sum() > 0;
        boolean warning = totalCredits && gpa < warningGpa;
        return new UserClient.Standing(level, gpa, hours, warning);
    }

    public GradeSummary summary(Long studentId) {
        List<GradeRecord> counted = countedRecords(studentId);
        return new GradeSummary(studentId,
                counted.stream().filter(GradeRecord::isPassed).map(GradeRecord::getCourseId).toList(),
                counted.stream().filter(g -> !g.isPassed()).map(GradeRecord::getCourseId).toList());
    }

    public Transcript transcript(Long studentId, boolean includeUnpublished) {
        Set<Long> published = publishedTermIds();
        List<GradeRecord> all = grades.findByStudentId(studentId);
        Set<Long> latestIds = countedRecords(studentId, published).stream().map(GradeRecord::getId).collect(Collectors.toSet());
        Map<Long, List<GradeRecord>> byTerm = new TreeMap<>();
        for (GradeRecord g : all) {
            if (!published.contains(g.getTermId()) && !includeUnpublished) continue;
            byTerm.computeIfAbsent(g.getTermId(), k -> new ArrayList<>()).add(g);
        }
        List<TermTranscript> terms = new ArrayList<>();
        for (var e : byTerm.entrySet()) {
            List<GradeRecord> list = e.getValue();
            terms.add(new TermTranscript(e.getKey(), published.contains(e.getKey()), gpaOf(list),
                    list.stream().filter(GradeRecord::isPassed).mapToInt(GradeRecord::getCredits).sum(),
                    list.stream().map(g -> toDto(g, !latestIds.contains(g.getId()) && published.contains(g.getTermId()))).toList()));
        }
        List<GradeRecord> counted = countedRecords(studentId, published);
        return new Transcript(studentId, gpaOf(counted), counted.stream().filter(GradeRecord::isPassed).mapToInt(GradeRecord::getCredits).sum(), terms);
    }

    List<GradeRecord> countedFor(Long studentId) { return countedRecords(studentId); }

    UserClient.AcademicInfo info(Long studentId) { return users.academicInfo(studentId); }

    private GradeResponse toDto(GradeRecord g) {
        Set<Long> latest = countedRecords(g.getStudentId()).stream().map(GradeRecord::getId).collect(Collectors.toSet());
        boolean published = publications.existsByTermIdAndPendingFalse(g.getTermId());
        return toDto(g, published && !latest.contains(g.getId()));
    }

    private GradeResponse toDto(GradeRecord g, boolean repeated) {
        return new GradeResponse(g.getId(), g.getStudentId(), g.getCourseId(), g.getCourseCode(), g.getTermId(), g.getCredits(),
                g.getScore(), g.getLetter(), g.getPoints(), g.isPassed(), g.getAttemptNo(), repeated);
    }
}
