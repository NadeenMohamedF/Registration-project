package com.uni.branching.dto;

import com.uni.branching.model.RoundStatus;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class Dtos {
    private Dtos() {}

    public record RoundMajorRequest(@NotNull Long majorId, @NotNull @DecimalMin("0.0") @DecimalMax("4.0") Double minGpa,
                                    @Min(1) Integer capacity) {}
    public record RoundRequest(@NotBlank String name, @NotEmpty @Valid List<RoundMajorRequest> majors) {}
    public record RoundMajorResponse(Long majorId, String majorName, double minGpa, Integer capacity) {}
    public record RoundResponse(Long id, String name, RoundStatus status, LocalDateTime createdAt, List<RoundMajorResponse> majors) {}

    public record PreferenceRequest(@NotEmpty List<@NotNull Long> majorIds) {}
    public record PreferenceResponse(Long roundId, Long studentId, double gpa, int earnedHours, List<Long> majorIds,
                                     LocalDateTime submittedAt) {}

    public record AllocationRow(Long studentId, String studentName, double gpa, int earnedHours, Long majorId,
                                String status, boolean manual) {}
    public record PreviewResponse(Long roundId, RoundStatus status, List<AllocationRow> rows, int unassigned) {
        public PreviewResponse withUnassigned() {
            return new PreviewResponse(roundId, status, rows, (int) rows.stream().filter(r -> r.majorId() == null).count());
        }
    }
    public record ResolveRequest(@NotNull Long majorId) {}
    public record PublishResponse(Long roundId, int assigned) {}
    public record MyResult(Long roundId, Long majorId, String majorName, String status) {}
}
