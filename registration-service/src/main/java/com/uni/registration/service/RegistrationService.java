package com.uni.registration.service;

import com.uni.registration.aop.Audited;
import com.uni.registration.aop.LogExecutionTime;
import com.uni.registration.client.*;
import com.uni.registration.client.ScheduleClient.*;
import com.uni.registration.common.ApiException;
import com.uni.registration.dto.Dtos.*;
import com.uni.registration.model.*;
import com.uni.registration.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import feign.FeignException;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class RegistrationService {
    @PersistenceContext
    private EntityManager entityManager;
    private final EnrollmentRepository enrollments;
    private final SectionSeatRepository seats;
    private final AuditLogRepository audit;
    private final SeatProvisioner provisioner;
    private final ScheduleClient schedule;
    private final UserClient users;
    private final CourseClient courses;
    private final GradeClient grades;
    private final FeeClient fees;
    private final int maxCredits;
    private final int maxCourses;
    private final int warningMaxCourses;

    public RegistrationService(EnrollmentRepository enrollments, SectionSeatRepository seats, AuditLogRepository audit,
                               SeatProvisioner provisioner, ScheduleClient schedule, UserClient users, CourseClient courses,
                               GradeClient grades, FeeClient fees,
                               @Value("${registration.max-credits}") int maxCredits,
                               @Value("${registration.max-courses}") int maxCourses,
                               @Value("${registration.warning-max-courses}") int warningMaxCourses) {
        this.enrollments = enrollments;
        this.seats = seats;
        this.audit = audit;
        this.provisioner = provisioner;
        this.schedule = schedule;
        this.users = users;
        this.courses = courses;
        this.grades = grades;
        this.fees = fees;
        this.maxCredits = maxCredits;
        this.maxCourses = maxCourses;
        this.warningMaxCourses = warningMaxCourses;
    }

    private static final List<EnrollmentStatus> ACTIVE = List.of(EnrollmentStatus.ENROLLED, EnrollmentStatus.WAITLISTED);

    // =====================================================================================
    //  REGISTER: the ordered rule checks, then seat or waitlist
    // =====================================================================================
    @Audited("register-course")
    @LogExecutionTime
    @Transactional
    public EnrollmentResponse register(Long studentId, Long sectionId) {
        // 1. section exists (404 comes from schedule-service)
        SectionView section = schedule.section(sectionId);
        // 2. live academic info
        UserClient.AcademicInfo me = users.academicInfo(studentId);
        if (!me.active()) throw ApiException.forbidden("Your account is deactivated");
        // 3. term is active (open for registration)
        TermView term = schedule.term(section.termId());
        LocalDateTime now = LocalDateTime.now();
        if (!"REGISTRATION".equals(term.status())) throw ApiException.conflict("Registration is not open for term " + term.name());
        if (term.registrationDeadline() != null && now.isAfter(term.registrationDeadline())) {
            throw ApiException.conflict("The registration deadline of this term has passed");
        }
        // 4. the registration window of the student's level is open
        WindowView window = schedule.windows(term.id()).stream().filter(w -> w.level() == me.level()).findFirst().orElse(null);
        if (window == null || now.isBefore(window.opensAt()) || now.isAfter(window.closesAt())) {
            throw ApiException.forbidden("The registration window for level " + me.level() + " is not open now");
        }
        // 5. curriculum / major check
        CourseClient.CurriculumCheck check = courses.check(section.courseId(), me.majorId());
        if (check.requiresMajor()) throw ApiException.forbidden("Choose a major first");
        if (!check.inCurriculum()) throw ApiException.forbidden("This course is not in your curriculum");
        SectionSeat seat = lockSeat(section);
        provisioner.lockStudent(studentId);
        // 6. not already enrolled / not already passed (retake only when failed)
        List<Enrollment> mine = enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, term.id(), ACTIVE);
        if (mine.stream().anyMatch(e -> e.getCourseId().equals(section.courseId()))) {
            throw ApiException.conflict("You are already registered (or waitlisted) in this course");
        }
        GradeClient.GradeSummary gs = grades.summary(studentId);
        if (gs.passedCourseIds().contains(section.courseId())) {
            throw ApiException.conflict("You already passed this course; retakes are allowed only for failed courses");
        }
        // 7. prerequisites passed
        List<Long> missing = courses.prerequisites(section.courseId()).stream()
                .filter(p -> !gs.passedCourseIds().contains(p)).toList();
        if (!missing.isEmpty()) throw ApiException.conflict("Prerequisites not passed (course ids): " + missing);
        // 8. no previous unpaid balance and a fee policy exists for the batch
        FeeClient.RegistrationStatus fee = fees.status(studentId, term.id(), me.studySystem(), me.admissionYear());
        if (!fee.policyExists()) throw ApiException.conflict("No fee policy is defined for your batch; contact the administration");
        if (fee.previousUnpaid().signum() > 0) {
            throw ApiException.conflict("You have a previous unpaid balance of " + fee.previousUnpaid() + "; pay it first");
        }
        checkScheduleAndLoad(section, me, mine);

        Enrollment e = new Enrollment();
        e.setStudentId(studentId);
        e.setSectionId(sectionId);
        e.setTermId(term.id());
        e.setCourseId(section.courseId());
        e.setCourseCode(section.courseCode());
        e.setCredits(section.credits());
        e.setStudySystem(me.studySystem());
        e.setAdmissionYear(me.admissionYear());
        if (seat.getEnrolledCount() < seat.getCapacity()) {
            e.setStatus(EnrollmentStatus.ENROLLED);
            seat.setEnrolledCount(seat.getEnrolledCount() + 1);
            seats.save(seat);
        } else {
            e.setStatus(EnrollmentStatus.WAITLISTED);
        }
        enrollments.save(e);
        log(e.getStatus() == EnrollmentStatus.ENROLLED ? "REGISTER" : "WAITLIST", studentId, studentId, e, section.courseCode());
        if (e.getStatus() == EnrollmentStatus.ENROLLED) syncInvoice(studentId, term.id(), me.studySystem(), me.admissionYear());
        return toDto(e, section);
    }

    // =====================================================================================
    //  DROP (before the drop deadline) with automatic waitlist promotion
    // =====================================================================================
    @Audited("drop-course")
    @LogExecutionTime
    @Transactional
    public void drop(Long studentId, Long enrollmentId) {
        Enrollment e = ownEnrollment(studentId, enrollmentId);
        if (e.getStatus() == EnrollmentStatus.DROPPED) throw ApiException.conflict("Already dropped");
        TermView term = schedule.term(e.getTermId());
        if (term.dropDeadline() != null && LocalDateTime.now().isAfter(term.dropDeadline())) {
            throw ApiException.conflict("The drop deadline of this term has passed");
        }
        SectionSeat seat = seats.lockById(e.getSectionId()).orElseThrow();
        lockParticipants(e, seat.getSectionId());
        boolean wasEnrolled = e.getStatus() == EnrollmentStatus.ENROLLED;
        if (wasEnrolled) {
            seat.setEnrolledCount(Math.max(0, seat.getEnrolledCount() - 1));
            e.setStatus(EnrollmentStatus.DROPPED);
            e.setDroppedAt(LocalDateTime.now());
            enrollments.save(e);
            promoteFromWaitlist(seat);
        } else {
            e.setStatus(EnrollmentStatus.DROPPED);
            e.setDroppedAt(LocalDateTime.now());
            enrollments.save(e);
        }
        log("DROP", studentId, studentId, e, e.getCourseCode());
        if (wasEnrolled) syncInvoice(studentId, e.getTermId(), e.getStudySystem(), e.getAdmissionYear());
    }

    private void checkScheduleAndLoad(SectionView section, UserClient.AcademicInfo me, List<Enrollment> mine) {
        List<Enrollment> enrolled = mine.stream().filter(e -> e.getStatus() == EnrollmentStatus.ENROLLED).toList();
        assertNoClash(section, enrolled, null);
        int credits = enrolled.stream().mapToInt(Enrollment::getCredits).sum();
        if (me.academicWarning() && enrolled.size() + 1 > warningMaxCourses) {
            throw ApiException.conflict("Academic warning (GPA below 2.0): you may register at most " + warningMaxCourses + " courses");
        }
        if (enrolled.size() + 1 > maxCourses) throw ApiException.conflict("Course limit per term is " + maxCourses);
        if (credits + section.credits() > maxCredits) throw ApiException.conflict("Credit-hour limit per term is " + maxCredits);
    }

    // Acquire section locks first, then affected student locks in a stable order.
    private void lockParticipants(Enrollment enrollment, Long sectionId) {
        Set<Long> students = new TreeSet<>();
        students.add(enrollment.getStudentId());
        for (Enrollment queued : enrollments.findBySectionIdAndStatusOrderByIdAsc(sectionId, EnrollmentStatus.WAITLISTED)) {
            students.add(queued.getStudentId());
        }
        students.forEach(provisioner::lockStudent);
        entityManager.refresh(enrollment);
        if (!sectionId.equals(enrollment.getSectionId()) || enrollment.getStatus() == EnrollmentStatus.DROPPED) {
            throw ApiException.conflict("Registration changed, refresh and try again");
        }
    }

    private void promoteFromWaitlist(SectionSeat seat) {
        List<Enrollment> queue = enrollments.findBySectionIdAndStatusOrderByIdAsc(seat.getSectionId(), EnrollmentStatus.WAITLISTED);
        if (queue.isEmpty()) return;
        SectionView section;
        try {
            section = schedule.section(seat.getSectionId());
        } catch (FeignException.NotFound missing) {
            // A legacy orphan may be dropped but cannot receive new students.
            return;
        }
        seat.setCapacity(section.capacity());
        for (Enrollment next : queue) {
            if (seat.getEnrolledCount() >= seat.getCapacity()) break;
            UserClient.AcademicInfo me = users.academicInfo(next.getStudentId());
            if (!me.active()) continue;
            List<Enrollment> mine = enrollments.findByStudentIdAndTermIdAndStatusIn(next.getStudentId(), next.getTermId(), ACTIVE);
            try {
                checkScheduleAndLoad(section, me, mine);
            } catch (ApiException ineligible) {
                // Keep the original place in the queue while trying the next student.
                continue;
            }
            next.setStatus(EnrollmentStatus.ENROLLED);
            enrollments.save(next);
            seat.setEnrolledCount(seat.getEnrolledCount() + 1);
            seats.save(seat);
            log("PROMOTE", next.getStudentId(), 0L, next, "promoted from waitlist");
            syncInvoice(next.getStudentId(), next.getTermId(), next.getStudySystem(), next.getAdmissionYear());
        }
    }

    // =====================================================================================
    //  SWITCH GROUP (atomic swap, before the group-change deadline)
    // =====================================================================================
    @Audited("switch-group")
    @LogExecutionTime
    @Transactional
    public EnrollmentResponse switchGroup(Long studentId, Long enrollmentId, Long targetSectionId) {
        Enrollment e = ownEnrollment(studentId, enrollmentId);
        if (e.getStatus() != EnrollmentStatus.ENROLLED) throw ApiException.conflict("Only an ENROLLED course can switch group");
        if (e.getSectionId().equals(targetSectionId)) throw ApiException.badRequest("You are already in this group");
        SectionView target = schedule.section(targetSectionId);
        if (!target.courseId().equals(e.getCourseId()) || !target.termId().equals(e.getTermId())) {
            throw ApiException.badRequest("The target group belongs to a different course or term");
        }
        TermView term = schedule.term(e.getTermId());
        if (term.groupChangeDeadline() != null && LocalDateTime.now().isAfter(term.groupChangeDeadline())) {
            throw ApiException.conflict("The group-change deadline of this term has passed");
        }
        // Lock both seat rows in id order (avoids deadlocks), then swap.
        Long first = Math.min(e.getSectionId(), targetSectionId), second = Math.max(e.getSectionId(), targetSectionId);
        SectionSeat s1 = provisioner.lockSection(first, target.capacity());
        SectionSeat s2 = provisioner.lockSection(second, target.capacity());
        lockParticipants(e, e.getSectionId());
        if (e.getStatus() != EnrollmentStatus.ENROLLED) throw ApiException.conflict("Enrollment changed");
        List<Enrollment> enrolled = enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, e.getTermId(), List.of(EnrollmentStatus.ENROLLED));
        assertNoClash(target, enrolled, e.getId());
        SectionSeat oldSeat = s1.getSectionId().equals(e.getSectionId()) ? s1 : s2;
        SectionSeat newSeat = oldSeat == s1 ? s2 : s1;
        if (newSeat.isRetired()) throw ApiException.conflict("Section is being deleted");
        newSeat.setCapacity(target.capacity());
        if (newSeat.getEnrolledCount() >= newSeat.getCapacity()) throw ApiException.conflict("The target group is full");
        newSeat.setEnrolledCount(newSeat.getEnrolledCount() + 1);
        oldSeat.setEnrolledCount(Math.max(0, oldSeat.getEnrolledCount() - 1));
        Long oldSectionId = e.getSectionId();
        e.setSectionId(targetSectionId);
        enrollments.save(e);
        seats.save(newSeat);
        seats.save(oldSeat);
        promoteFromWaitlist(oldSeat);
        audit.save(auditRow("SWITCH", studentId, studentId, targetSectionId, e.getTermId(), "from section " + oldSectionId + " to " + targetSectionId));
        return toDto(e, target);
    }

    // =====================================================================================
    //  READS
    // =====================================================================================
    public List<EnrollmentResponse> myEnrollments(Long studentId, Long termId) {
        List<Enrollment> list = enrollments.findByStudentIdOrderByIdDesc(studentId).stream()
                .filter(e -> e.getStatus() != EnrollmentStatus.DROPPED && (termId == null || e.getTermId().equals(termId))).toList();
        Map<Long, SectionView> sections = new HashMap<>();
        List<EnrollmentResponse> result = new ArrayList<>();
        for (Enrollment e : list) {
            try {
                result.add(toDto(e, sections.computeIfAbsent(e.getSectionId(), schedule::section)));
            } catch (FeignException.NotFound missing) {
                // Older data may still reference a deleted section. Keep the drop action available.
                result.add(toDto(e, null));
            }
        }
        return result;
    }

    public List<TimetableEntry> timetable(Long studentId, Long termId) {
        Map<Long, SectionView> sections = schedule.sections(termId).stream().collect(Collectors.toMap(SectionView::id, s -> s));
        return enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, termId, List.of(EnrollmentStatus.ENROLLED)).stream()
                .map(e -> new Object[]{e, sections.get(e.getSectionId())}).filter(a -> a[1] != null)
                .map(a -> {
                    SectionView s = (SectionView) a[1];
                    return new TimetableEntry(s.dayOfWeek(), s.startTime(), s.endTime(), s.courseCode(), s.courseName(),
                            s.groupNumber(), s.hall(), s.instructor(), ((Enrollment) a[0]).getId());
                })
                .sorted(Comparator.comparing((TimetableEntry t) -> DayOfWeek.valueOf(t.dayOfWeek()).getValue()).thenComparing(TimetableEntry::startTime))
                .toList();
    }

    public RegistrationSummary summary(Long studentId, Long termId) {
        UserClient.AcademicInfo me = users.academicInfo(studentId);
        List<Enrollment> list = enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, termId, ACTIVE);
        List<Enrollment> enrolled = list.stream().filter(e -> e.getStatus() == EnrollmentStatus.ENROLLED).toList();
        return new RegistrationSummary(termId, enrolled.size(), list.size() - enrolled.size(),
                enrolled.stream().mapToInt(Enrollment::getCredits).sum(), maxCredits, maxCourses,
                me.academicWarning(), me.academicWarning() ? warningMaxCourses : maxCourses);
    }

    /** Sections of a term with a flag telling whether this student may register in it, and why not. */
    public List<EligibleSection> eligibleSections(Long studentId, Long termId) {
        UserClient.AcademicInfo me = users.academicInfo(studentId);
        GradeClient.GradeSummary gs = grades.summary(studentId);
        Set<Long> active = enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, termId, ACTIVE).stream()
                .map(Enrollment::getCourseId).collect(Collectors.toSet());
        Map<Long, String> reasonByCourse = new HashMap<>();
        List<EligibleSection> out = new ArrayList<>();
        for (SectionView s : schedule.sections(termId)) {
            String reason = reasonByCourse.computeIfAbsent(s.courseId(), cid -> {
                CourseClient.CurriculumCheck c = courses.check(cid, me.majorId());
                if (c.requiresMajor()) return "Choose a major first";
                if (!c.inCurriculum()) return "Not in your curriculum";
                if (gs.passedCourseIds().contains(cid)) return "Already passed";
                if (active.contains(cid)) return "Already registered";
                List<Long> missing = courses.prerequisites(cid).stream().filter(p -> !gs.passedCourseIds().contains(p)).toList();
                return missing.isEmpty() ? null : "Missing prerequisites";
            });
            int left = seats.findById(s.id()).map(x -> x.getCapacity() - x.getEnrolledCount()).orElse(s.capacity());
            out.add(new EligibleSection(s, reason == null, reason, Math.max(0, left)));
        }
        return out;
    }

    public List<EnrollmentView> enrollmentViews(Long termId, Long courseId, EnrollmentStatus status) {
        List<Enrollment> list = courseId != null
                ? enrollments.findByTermIdAndCourseIdAndStatus(termId, courseId, status)
                : enrollments.findByTermIdAndStatus(termId, status);
        return list.stream().map(e -> new EnrollmentView(e.getId(), e.getStudentId(), e.getSectionId(), e.getTermId(),
                e.getCourseId(), e.getCredits(), e.getStatus().name())).toList();
    }

    public List<AuditResponse> auditLog(Long studentId) {
        return (studentId == null ? audit.findTop200ByOrderByIdDesc() : audit.findByStudentIdOrderByIdDesc(studentId)).stream()
                .map(a -> new AuditResponse(a.getId(), a.getAction(), a.getStudentId(), a.getActorId(), a.getSectionId(),
                        a.getTermId(), a.getDetails(), a.getAt())).toList();
    }

    // =====================================================================================
    //  helpers
    // =====================================================================================
    @Transactional
    public void retireSection(Long sectionId) {
        SectionSeat seat = provisioner.lockSection(sectionId, 0);
        if (enrollments.existsBySectionIdAndStatusIn(sectionId, ACTIVE)) {
            throw ApiException.conflict("Section has active registrations or a waitlist");
        }
        // Prevent an in-flight registration from using a section fetched before deletion.
        seat.setRetired(true);
    }

    private SectionSeat lockSeat(SectionView section) {
        SectionSeat seat = provisioner.lockSection(section.id(), section.capacity());
        if (seat.isRetired()) throw ApiException.conflict("Section is being deleted");
        seat.setCapacity(section.capacity());   // follow capacity changes made by the admin
        return seat;
    }

    private Enrollment ownEnrollment(Long studentId, Long enrollmentId) {
        Enrollment e = enrollments.findById(enrollmentId).orElseThrow(() -> ApiException.notFound("Registration " + enrollmentId + " not found"));
        if (!e.getStudentId().equals(studentId)) throw ApiException.forbidden("This registration belongs to another student");
        return e;
    }

    private void assertNoClash(SectionView candidate, List<Enrollment> enrolled, Long ignoreEnrollmentId) {
        if (enrolled.isEmpty()) return;
        Map<Long, SectionView> sections = schedule.sections(candidate.termId()).stream().collect(Collectors.toMap(SectionView::id, s -> s));
        LocalTime start = LocalTime.parse(candidate.startTime()), end = LocalTime.parse(candidate.endTime());
        for (Enrollment other : enrolled) {
            if (other.getId().equals(ignoreEnrollmentId)) continue;
            SectionView o = sections.get(other.getSectionId());
            if (o == null || !o.dayOfWeek().equals(candidate.dayOfWeek())) continue;
            if (LocalTime.parse(o.startTime()).isBefore(end) && start.isBefore(LocalTime.parse(o.endTime()))) {
                throw ApiException.conflict("Time clash with " + o.courseCode() + " (" + o.dayOfWeek() + " " + o.startTime() + "-" + o.endTime() + ")");
            }
        }
    }

    @Audited("admin-sync-invoice")
    @Transactional
    public void reconcileInvoice(InvoiceSyncRequest request) {
        schedule.term(request.termId());
        provisioner.lockStudent(request.studentId());
        UserClient.AcademicInfo student = users.academicInfo(request.studentId());
        List<FeeClient.CourseItem> items = billableCourses(request.studentId(), request.termId());
        if (items.isEmpty()) throw ApiException.conflict("This student has no enrolled courses in the selected term");
        fees.sync(new FeeClient.SyncRequest(request.studentId(), request.termId(),
                student.studySystem(), student.admissionYear(), items));
    }

    private void syncInvoice(Long studentId, Long termId, String studySystem, Integer admissionYear) {
        fees.sync(new FeeClient.SyncRequest(studentId, termId, studySystem, admissionYear, billableCourses(studentId, termId)));
    }

    /** Fees are calculated from enrolled courses; waitlisted courses are excluded. */
    private List<FeeClient.CourseItem> billableCourses(Long studentId, Long termId) {
        return enrollments.findByStudentIdAndTermIdAndStatusIn(studentId, termId, List.of(EnrollmentStatus.ENROLLED)).stream()
                .map(e -> new FeeClient.CourseItem(e.getCourseId(), e.getCourseCode(), e.getCredits())).toList();
    }

    private void log(String action, Long studentId, Long actorId, Enrollment e, String details) {
        audit.save(auditRow(action, studentId, actorId, e.getSectionId(), e.getTermId(), details));
    }

    private AuditLog auditRow(String action, Long studentId, Long actorId, Long sectionId, Long termId, String details) {
        AuditLog a = new AuditLog();
        a.setAction(action);
        a.setStudentId(studentId);
        a.setActorId(actorId);
        a.setSectionId(sectionId);
        a.setTermId(termId);
        a.setDetails(details);
        return a;
    }

    private EnrollmentResponse toDto(Enrollment e, SectionView s) {
        Integer pos = null;
        if (e.getStatus() == EnrollmentStatus.WAITLISTED) {
            pos = 1;
            for (Enrollment w : enrollments.findBySectionIdAndStatusOrderByIdAsc(e.getSectionId(), EnrollmentStatus.WAITLISTED)) {
                if (w.getId().equals(e.getId())) break;
                pos++;
            }
        }
        return new EnrollmentResponse(e.getId(), e.getStudentId(), e.getSectionId(), e.getTermId(), e.getCourseId(),
                e.getCredits(), e.getStatus(), pos, s, e.getCreatedAt());
    }
}
