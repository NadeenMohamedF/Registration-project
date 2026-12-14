package com.uni.registration.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "course-service")
public interface CourseClient {
    record CurriculumCheck(Long courseId, boolean inCurriculum, boolean requiresMajor, Integer level) {}

    @GetMapping("/api/curriculum/check")
    CurriculumCheck check(@RequestParam("courseId") Long courseId, @RequestParam(value = "majorId", required = false) Long majorId);

    @GetMapping("/api/courses/{id}/prerequisites")
    List<Long> prerequisites(@PathVariable("id") Long courseId);
}
