package com.uni.grade.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@FeignClient(name = "user-service")
public interface UserClient {
    record AcademicInfo(Long userId, String studentCode, String name, String studySystem, Integer admissionYear,
                        Long majorId, int level, double gpa, int earnedHours, boolean academicWarning, boolean active) {}
    record Standing(int level, double gpa, int earnedHours, boolean academicWarning) {}

    record StandingUpdate(Long studentId, Standing standing) {}
    record StandingBatch(List<StandingUpdate> updates) {}

    @PutMapping("/api/users/grade-publications/{batchId}")
    void publishStanding(@PathVariable("batchId") UUID batchId, @RequestBody StandingBatch batch);

    @GetMapping("/api/users/{id}/academic-info")
    AcademicInfo academicInfo(@PathVariable("id") Long id);

    @PutMapping("/api/users/{id}/academic-standing")
    AcademicInfo updateStanding(@PathVariable("id") Long id, @RequestBody Standing s);
}
