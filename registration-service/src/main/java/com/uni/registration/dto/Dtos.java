package com.uni.registration.dto;

import com.uni.registration.client.ScheduleClient.SectionView;
import com.uni.registration.model.EnrollmentStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@NotNull Long sectionId) {}
    public record InvoiceSyncRequest(@NotNull @Positive Long studentId, @NotNull @Positive Long termId) {}
    public record SwitchRequest(@NotNull Long targetSectionId) {}

    public record EnrollmentResponse(Long id, Long studentId, Long sectionId, Long termId, Long courseId, int credits,
                                     EnrollmentStatus status, Integer waitlistPosition, SectionView section,
                                     LocalDateTime createdAt) {}

    /** Plain enrollment row used by other services (exam seating, grade entry). */
    public record EnrollmentView(Long id, Long studentId, Long sectionId, Long termId, Long courseId, int credits, String status) {}

    public record EligibleSection(SectionView section, boolean eligible, String reason, int seatsLeft) {}

    public record TimetableEntry(String dayOfWeek, String startTime, String endTime, String courseCode, String courseName,
                                 int groupNumber, String hall, String instructor, Long enrollmentId) {}

    public record RegistrationSummary(Long termId, int enrolledCourses, int waitlistedCourses, int enrolledCredits,
                                      int maxCredits, int maxCourses, boolean academicWarning, int courseCap) {}

    public record AuditResponse(Long id, String action, Long studentId, Long actorId, Long sectionId, Long termId,
                                String details, LocalDateTime at) {}
}
