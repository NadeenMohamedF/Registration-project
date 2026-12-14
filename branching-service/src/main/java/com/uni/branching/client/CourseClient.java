package com.uni.branching.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@FeignClient(name = "course-service")
public interface CourseClient {
    record MajorView(Long id, String code, String name, boolean active) {}
    record StudySystemView(Long id, String code, int specializationLevel) {}

    @GetMapping("/api/majors/{id}")
    MajorView major(@PathVariable("id") Long id);

    @GetMapping("/api/study-systems")
    List<StudySystemView> systems();
}
