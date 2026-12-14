package com.uni.user.service;

import com.uni.user.aop.Audited;
import com.uni.user.aop.LogExecutionTime;
import com.uni.user.client.CourseClient;
import com.uni.user.common.ApiException;
import com.uni.user.dto.Dtos.*;
import com.uni.user.model.*;
import com.uni.user.repository.MajorAuditRepository;
import com.uni.user.repository.UserRepository;
import com.uni.user.security.JwtService;
import feign.FeignException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
public class UserService {
    @PersistenceContext
    private EntityManager entityManager;
    private final UserRepository users;
    private final MajorAuditRepository audits;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final CourseClient courses;
    private final JdbcTemplate jdbc;

    public UserService(UserRepository users, MajorAuditRepository audits, PasswordEncoder encoder,
                       JwtService jwt, CourseClient courses, JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.users = users;
        this.audits = audits;
        this.encoder = encoder;
        this.jwt = jwt;
        this.courses = courses;
    }

    // ---- registration & login -------------------------------------------------------------

    @Audited("student-self-registration")
    @LogExecutionTime
    @Transactional
    public UserResponse register(RegisterRequest r) {
        // Business rule: CREDIT students choose a major at admission; MAINSTREAM students have none yet.
        if (r.studySystem() == StudySystem.CREDIT && r.majorId() == null) {
            throw ApiException.badRequest("majorId is required for CREDIT students");
        }
        if (r.studySystem() == StudySystem.MAINSTREAM && r.majorId() != null) {
            throw ApiException.badRequest("majorId must be empty for MAINSTREAM students (major is chosen at level 3)");
        }
        User u = new User();
        u.setStudentCode(r.studentCode());
        u.setName(r.name());
        u.setEmail(r.email().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(Role.STUDENT);
        u.setStudySystem(r.studySystem());
        u.setAdmissionYear(r.admissionYear());
        u.setMajorId(r.majorId());
        checkUnique(u);
        if (r.majorId() != null) checkCreditMajor(r.majorId());
        return toResponse(users.save(u));
    }

    @LogExecutionTime
    public LoginResponse login(LoginRequest r) {
        User u = users.findByEmailIgnoreCase(r.email())
                .orElseThrow(() -> new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (!encoder.matches(r.password(), u.getPasswordHash())) {
            throw new ApiException(org.springframework.http.HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if (!u.isActive()) throw ApiException.forbidden("Account is deactivated");
        return new LoginResponse(jwt.createToken(u.getId(), u.getEmail(), u.getRole().name(), u.getName(), u.getSessionVersion()),
                u.getId(), u.getRole().name(), u.getName());
    }

    // ---- profile ----------------------------------------------------------------------------

    public UserResponse get(Long id) { return toResponse(find(id)); }

    @Audited("update-own-profile")
    @Transactional
    public UserResponse updateProfile(Long id, UpdateProfileRequest r) {
        User u = find(id);
        u.setPhone(r.phone());
        u.setAddress(r.address());
        return toResponse(users.save(u));
    }

    // ---- admin ------------------------------------------------------------------------------

    @Audited("admin-create-user")
    @Transactional
    public UserResponse adminCreate(AdminCreateUserRequest r) {
        User u = new User();
        u.setName(r.name());
        u.setEmail(r.email().toLowerCase());
        u.setPasswordHash(encoder.encode(r.password()));
        u.setRole(r.role());
        if (r.role() == Role.STUDENT) {
            if (r.studentCode() == null || r.studentCode().isBlank() || r.studySystem() == null || r.admissionYear() == null) {
                throw ApiException.badRequest("studentCode, studySystem and admissionYear are required for students");
            }
            if (r.studySystem() == StudySystem.CREDIT && r.majorId() == null) {
                throw ApiException.badRequest("majorId is required for CREDIT students");
            }
            if (r.studySystem() == StudySystem.MAINSTREAM && r.majorId() != null) {
                throw ApiException.badRequest("majorId must be empty for MAINSTREAM students");
            }
            u.setStudentCode(r.studentCode());
            u.setStudySystem(r.studySystem());
            u.setAdmissionYear(r.admissionYear());
            u.setMajorId(r.majorId());
            if (r.majorId() != null) checkCreditMajor(r.majorId());
        }
        checkUnique(u);
        return toResponse(users.save(u));
    }

    public List<UserResponse> list(Role role) {
        return (role == null ? users.findAll() : users.findByRole(role)).stream().map(this::toResponse).toList();
    }

    @Audited("set-user-active")
    @Transactional
    public UserResponse setActive(Long id, boolean active) {
        User u = find(id);
        if (!active && u.isActive()) u.setSessionVersion(u.getSessionVersion() + 1);
        u.setActive(active);
        return toResponse(users.save(u));
    }

    /** Change a student's major. Every change is audited (old major, new major, who). */
    @Audited("change-major")
    @LogExecutionTime
    @Transactional
    public UserResponse changeMajor(Long id, Long majorId, Long changedBy) {
        User u = find(id);
        if (u.getRole() != Role.STUDENT) throw ApiException.badRequest("Only students have a major");
        getMajor(majorId);
        MajorAudit a = new MajorAudit();
        a.setUserId(id);
        a.setOldMajorId(u.getMajorId());
        a.setNewMajorId(majorId);
        a.setChangedBy(changedBy);
        audits.save(a);
        u.setMajorId(majorId);
        return toResponse(users.save(u));
    }

    @Transactional
    public void publishMajors(Long roundId, List<Assignment> assignments, Long changedBy) {
        if (entityManager.find(MajorPublication.class, roundId) != null) return;
        entityManager.persist(new MajorPublication(roundId));
        entityManager.flush();
        for (Assignment assignment : assignments) {
            changeMajor(assignment.studentId(), assignment.majorId(), changedBy);
        }
    }

    public List<MajorAuditResponse> majorAudit(Long id) {
        find(id);
        return audits.findByUserIdOrderByChangedAtDesc(id).stream()
                .map(a -> new MajorAuditResponse(a.getId(), a.getUserId(), a.getOldMajorId(), a.getNewMajorId(),
                        a.getChangedBy(), a.getChangedAt())).toList();
    }

    public AcademicInfo academicInfo(Long id) {
        User u = find(id);
        if (u.getRole() != Role.STUDENT) throw ApiException.badRequest("Not a student account");
        return toAcademicInfo(u);
    }

    private AcademicInfo toAcademicInfo(User u) {
        return new AcademicInfo(u.getId(), u.getStudentCode(), u.getName(), u.getStudySystem(), u.getAdmissionYear(),
                u.getMajorId(), u.getLevel(), u.getGpa(), u.getEarnedHours(), u.isAcademicWarning(), u.isActive());
    }

    @Audited("apply-grade-standing-batch")
    @Transactional
    public void applyStandingBatch(UUID batchId, StandingBatch batch) {
        // A duplicate request waits for the first transaction, then becomes a no-op if it committed.
        int inserted = jdbc.update("insert into grade_standing_receipts (id) values (?) on conflict do nothing", batchId);
        if (inserted == 0) return;
        if (batch.updates().stream().map(StandingUpdate::studentId).distinct().count() != batch.updates().size()) {
            throw ApiException.badRequest("A grade standing batch cannot repeat a student");
        }
        batch.updates().stream().sorted(Comparator.comparing(StandingUpdate::studentId))
                .forEach(update -> updateStanding(update.studentId(), update.standing()));
    }

    /** Called by grade-service after a grade is corrected, and used by the admin standing editor. */
    @Audited("update-academic-standing")
    @Transactional
    public AcademicInfo updateStanding(Long id, StandingRequest r) {
        User u = users.findLockedById(id).orElseThrow(() -> ApiException.notFound("User " + id + " not found"));
        if (u.getRole() != Role.STUDENT) throw ApiException.badRequest("Not a student account");
        u.setLevel(r.level());
        u.setGpa(r.gpa());
        u.setEarnedHours(r.earnedHours());
        u.setAcademicWarning(r.academicWarning());
        return toAcademicInfo(u);
    }

    // ---- helpers ----------------------------------------------------------------------------

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User " + id + " not found"));
    }

    private void checkUnique(User u) {
        if (users.existsByEmailIgnoreCase(u.getEmail())) throw ApiException.conflict("Email already registered");
        if (u.getStudentCode() != null && users.existsByStudentCode(u.getStudentCode())) {
            throw ApiException.conflict("Student code already registered");
        }
    }

    private void checkCreditMajor(Long majorId) {
        CourseClient.MajorEligibility major = getMajor(majorId);
        if (!major.active() || major.studySystem() != StudySystem.CREDIT) {
            throw ApiException.badRequest("Select an active major for the Credit study system");
        }
    }

    private CourseClient.MajorEligibility getMajor(Long majorId) {
        try {
            return courses.getMajor(majorId);
        } catch (FeignException.NotFound e) {
            throw ApiException.badRequest("Major " + majorId + " does not exist");
        }
    }

    private UserResponse toResponse(User u) {
        return new UserResponse(u.getId(), u.getStudentCode(), u.getName(), u.getEmail(), u.getRole().name(),
                u.getStudySystem(), u.getAdmissionYear(), u.getMajorId(), u.getPhone(), u.getAddress(), u.isActive());
    }
}
