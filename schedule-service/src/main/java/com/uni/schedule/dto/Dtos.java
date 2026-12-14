package com.uni.schedule.dto;

import com.uni.schedule.model.TermStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.time.*;

public final class Dtos {
    private Dtos() {}

    public record TermRequest(@NotBlank @Size(max = 60) String name,
                              @NotNull LocalDate startDate, @NotNull LocalDate endDate,
                              @NotNull LocalDateTime registrationDeadline,
                              @NotNull LocalDateTime dropDeadline,
                              @NotNull LocalDateTime groupChangeDeadline) {}
    public record TermResponse(Long id, String name, TermStatus status, LocalDate startDate, LocalDate endDate,
                               LocalDateTime registrationDeadline, LocalDateTime dropDeadline, LocalDateTime groupChangeDeadline) {}
    public record StatusRequest(@NotNull TermStatus status) {}

    public record WindowRequest(@NotNull Long termId, @NotNull @Min(1) @Max(4) Integer level,
                                @NotNull LocalDateTime opensAt, @NotNull LocalDateTime closesAt) {}
    public record WindowResponse(Long id, Long termId, int level, LocalDateTime opensAt, LocalDateTime closesAt) {}

    public record SectionRequest(@NotNull Long termId, @NotNull Long courseId, @NotNull @Min(1) Integer groupNumber,
                                 @NotNull DayOfWeek dayOfWeek, @NotNull @Schema(type = "string", example = "09:00:00") LocalTime startTime, @NotNull @Schema(type = "string", example = "11:00:00") LocalTime endTime,
                                 @NotBlank String hall, @NotBlank String instructor, @NotNull @Min(1) Integer capacity) {}
    public record SectionResponse(Long id, Long termId, Long courseId, String courseCode, String courseName, int credits,
                                  int groupNumber, DayOfWeek dayOfWeek, @Schema(type = "string", example = "09:00:00") LocalTime startTime, @Schema(type = "string", example = "11:00:00") LocalTime endTime,
                                  String hall, String instructor, int capacity) {}

    public record HallRequest(@NotBlank String name, @NotNull @Min(1) Integer capacity) {}
    public record HallResponse(Long id, String name, int capacity) {}

    public record ExamRequest(@NotNull Long termId, @NotNull Long courseId, @NotNull LocalDate examDate,
                              @NotNull @Schema(type = "string", example = "09:00:00") LocalTime startTime, @NotNull @Schema(type = "string", example = "11:00:00") LocalTime endTime) {}
    public record ExamResponse(Long id, Long termId, Long courseId, String courseCode, LocalDate examDate,
                               @Schema(type = "string", example = "09:00:00") LocalTime startTime, @Schema(type = "string", example = "11:00:00") LocalTime endTime) {}

    public record SeatResponse(Long id, Long examId, Long studentId, Long hallId, String hallName, Integer seatNo, String status) {}
    public record MySeatResponse(ExamResponse exam, String status, String hallName, Integer seatNo) {}
}
