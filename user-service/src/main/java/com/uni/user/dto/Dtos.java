package com.uni.user.dto;

import com.uni.user.model.Role;
import com.uni.user.model.StudySystem;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Size(max = 30) String studentCode,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100, message = "must be 8-100 characters") String password,
            @NotNull StudySystem studySystem,
            @NotNull @Min(2000) @Max(2100) Integer admissionYear,
            Long majorId) {}

    public record LoginRequest(@NotBlank @Email String email, @NotBlank String password) {}

    public record LoginResponse(String token, Long userId, String role, String name) {}

    public record AdminCreateUserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Role role,
            String studentCode,
            StudySystem studySystem,
            @Min(2000) @Max(2100) Integer admissionYear,
            Long majorId) {}

    public record UpdateProfileRequest(
            @Size(max = 30) @Pattern(regexp = "^[0-9+\\-\\s]*$", message = "phone may contain digits, +, - and spaces only") String phone,
            @Size(max = 255) String address) {}

    public record ActiveRequest(@NotNull Boolean active) {}

    public record Assignment(@NotNull Long studentId, @NotNull Long majorId) {}

    public record MajorRequest(@NotNull Long majorId) {}

    public record StandingRequest(
            @NotNull @Min(1) @Max(4) Integer level,
            @NotNull @DecimalMin("0.0") @DecimalMax("4.0") Double gpa,
            @NotNull @Min(0) Integer earnedHours,
            @NotNull Boolean academicWarning) {}

    public record StandingUpdate(@NotNull @Positive Long studentId, @NotNull @Valid StandingRequest standing) {}
    public record StandingBatch(@NotEmpty List<@NotNull @Valid StandingUpdate> updates) {}

    public record UserResponse(Long id, String studentCode, String name, String email, String role,
                               StudySystem studySystem, Integer admissionYear, Long majorId,
                               String phone, String address, boolean active) {}

    public record AcademicInfo(Long userId, String studentCode, String name, StudySystem studySystem,
                               Integer admissionYear, Long majorId, int level, double gpa,
                               int earnedHours, boolean academicWarning, boolean active) {}

    public record MajorAuditResponse(Long id, Long userId, Long oldMajorId, Long newMajorId, Long changedBy,
                                     java.time.LocalDateTime changedAt) {}
}
