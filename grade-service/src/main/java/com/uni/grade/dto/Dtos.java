package com.uni.grade.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    public record GradeRequest(@NotNull Long studentId, @NotNull Long courseId, @NotNull Long termId,
                               @NotNull @Min(0) @Max(100) Integer score) {}
    public record BulkEntry(@NotNull Long studentId, @NotNull Long courseId, @NotNull @Min(0) @Max(100) Integer score) {}
    public record BulkRequest(@NotNull Long termId, @NotEmpty @Valid List<BulkEntry> entries) {}
    public record CorrectionRequest(@NotNull @Min(0) @Max(100) Integer score, @NotBlank String reason) {}

    public record GradeResponse(Long id, Long studentId, Long courseId, String courseCode, Long termId, int credits,
                                int score, String letter, double points, boolean passed, int attemptNo, boolean repeated) {}

    public record TermTranscript(Long termId, boolean published, double termGpa, int termHours, List<GradeResponse> grades) {}
    public record Transcript(Long studentId, double cumulativeGpa, int earnedHours, List<TermTranscript> terms) {}

    public record GradeSummary(Long studentId, List<Long> passedCourseIds, List<Long> failedCourseIds) {}

    public record PublishResponse(Long termId, int studentsUpdated, int gradesPublished) {}

    public record LevelProgress(int level, int requiredCredits, int earnedCredits) {}
    public record CategoryProgress(String category, int requiredCredits, int earnedCredits) {}
    public record ItemProgress(Long courseId, String courseCode, String courseName, int credits, int level,
                               String category, boolean compulsory, String status) {}
    public record DegreeProgress(Long studentId, Long majorId, int earnedHours, int requiredHours, double percent,
                                 List<LevelProgress> levels, List<CategoryProgress> categories,
                                 List<ItemProgress> items) {}

    public record GraduationCheck(Long studentId, boolean eligible, double gpa, List<String> missing) {}
}
