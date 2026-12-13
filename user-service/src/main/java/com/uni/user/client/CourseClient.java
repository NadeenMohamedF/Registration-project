package com.uni.user.client;

import com.uni.user.model.StudySystem;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "course-service")
public interface CourseClient {
    record MajorEligibility(boolean active, StudySystem studySystem) {}

    @GetMapping("/api/majors/{id}")
    MajorEligibility getMajor(@PathVariable("id") Long id);
}
