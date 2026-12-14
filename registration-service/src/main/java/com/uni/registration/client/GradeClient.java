package com.uni.registration.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "grade-service")
public interface GradeClient {
    record GradeSummary(Long studentId, List<Long> passedCourseIds, List<Long> failedCourseIds) {}

    @GetMapping("/api/students/{id}/grade-summary")
    GradeSummary summary(@PathVariable("id") Long studentId);
}
