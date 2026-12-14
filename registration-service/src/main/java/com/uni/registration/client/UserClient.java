package com.uni.registration.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "user-service")
public interface UserClient {
    record AcademicInfo(Long userId, String studentCode, String name, String studySystem, Integer admissionYear,
                        Long majorId, int level, double gpa, int earnedHours, boolean academicWarning, boolean active) {}

    @GetMapping("/api/users/{id}/academic-info")
    AcademicInfo academicInfo(@PathVariable("id") Long id);
}
