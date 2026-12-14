package com.uni.branching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "user-service")
public interface UserClient {
    record AcademicInfo(Long userId, String studentCode, String name, String studySystem, Integer admissionYear,
                        Long majorId, int level, double gpa, int earnedHours, boolean academicWarning, boolean active) {}
    record Assignment(Long studentId, Long majorId) {}

    @GetMapping("/api/users/{id}/academic-info")
    AcademicInfo academicInfo(@PathVariable("id") Long id);

    @PutMapping("/api/users/major-publications/{roundId}")
    void publish(@PathVariable("roundId") Long roundId, @RequestBody List<Assignment> assignments);
}
