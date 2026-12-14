package com.uni.course.dto;

import com.uni.course.model.Category;
import jakarta.validation.constraints.*;

import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record StudySystemRequest(@NotNull @Min(1) @Max(4) Integer specializationLevel) {}
    public record StudySystemResponse(Long id, String code, int specializationLevel) {}

    public record MajorRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 120) String name) {}
    public record MajorResponse(Long id, String code, String name, boolean active, String studySystem) {}

    public record CourseRequest(@NotBlank @Size(max = 20) String code, @NotBlank @Size(max = 150) String name,
                                @NotNull @Min(0) @Max(6) Integer credits) {}
    public record CourseResponse(Long id, String code, String name, int credits, boolean active) {}

    public record PrerequisitesRequest(@NotNull List<Long> prerequisiteIds) {}
    public record PrerequisiteEdge(Long courseId, Long prerequisiteId) {}

    public record CurriculumItemRequest(@NotNull Long courseId, @NotNull @Min(1) @Max(4) Integer level,
                                        @NotNull Category category, @NotNull Boolean compulsory,
                                        Long majorId) {}
    public record CurriculumItemResponse(Long id, Long courseId, String courseCode, String courseName, int credits,
                                         int level, Category category, boolean compulsory, Long majorId) {}

    public record CurriculumCheck(Long courseId, boolean inCurriculum, boolean requiresMajor, Integer level) {}
}
