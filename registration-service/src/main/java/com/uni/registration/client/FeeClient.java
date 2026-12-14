package com.uni.registration.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@FeignClient(name = "fee-service")
public interface FeeClient {
    record RegistrationStatus(Long studentId, BigDecimal previousUnpaid, boolean policyExists) {}
    record CourseItem(Long courseId, String courseCode, int credits) {}
    record SyncRequest(Long studentId, Long termId, String studySystem, Integer admissionYear, List<CourseItem> courses) {}

    @GetMapping("/api/fees/students/{id}/registration-status")
    RegistrationStatus status(@PathVariable("id") Long studentId, @RequestParam("termId") Long termId,
                              @RequestParam("studySystem") String studySystem, @RequestParam("admissionYear") Integer admissionYear);

    @PostMapping("/api/fees/invoices/sync")
    Object sync(@RequestBody SyncRequest r);
}
