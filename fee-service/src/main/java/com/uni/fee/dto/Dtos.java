package com.uni.fee.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

public final class Dtos {
    private Dtos() {}

    public record PolicyRequest(
            @NotBlank @Pattern(regexp = "MAINSTREAM|CREDIT", message = "must be MAINSTREAM or CREDIT") String studySystem,
            @NotNull @Min(2000) @Max(2100) Integer admissionYear,
            @NotNull @DecimalMin(value = "0.01", message = "must be positive") BigDecimal unitRate,
            @NotNull @DecimalMin("0.00") BigDecimal studyExpenses,
            @NotNull @DecimalMin("0.00") BigDecimal bookFee) {}

    public record PolicyResponse(Long id, String studySystem, String unitType, int admissionYear, BigDecimal unitRate,
                                 BigDecimal studyExpenses, BigDecimal bookFee) {}

    public record CourseItem(@NotNull Long courseId, @NotBlank String courseCode, @NotNull @Min(0) @Max(6) Integer credits) {}

    public record SyncRequest(@NotNull Long studentId, @NotNull Long termId,
                              @NotBlank String studySystem, @NotNull Integer admissionYear,
                              @NotNull @Valid List<CourseItem> courses) {}

    public record LineResponse(Long courseId, String courseCode, int units, BigDecimal unitRate, BigDecimal amount) {}

    public record InvoiceResponse(Long id, Long studentId, Long termId, String unitType, BigDecimal tuition,
                                  BigDecimal studyExpenses, BigDecimal bookFee, BigDecimal total, BigDecimal paid,
                                  BigDecimal outstanding, String status, List<LineResponse> lines) {}

    public record PaymentRequest(@NotNull @DecimalMin(value = "0.01", message = "must be positive") BigDecimal amount) {}

    public record PaymentResponse(Long id, BigDecimal amount, String allocation, java.time.LocalDateTime paidAt) {}

    public record BalanceResponse(Long studentId, BigDecimal totalOutstanding, BigDecimal credit) {}

    public record RegistrationStatus(Long studentId, BigDecimal previousUnpaid, boolean policyExists) {}

    public record PaidStatusRequest(@NotNull Long termId, @NotNull List<Long> studentIds) {}

    public record PaidStatusResponse(Long termId, Map<Long, Boolean> paid) {}
}
