package com.uni.grade.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "course-service")
public interface CourseClient {
    record CurriculumItem(Long id, Long courseId, String courseCode, String courseName, int credits, int level,
                          String category, boolean compulsory, Long majorId) {}
    @GetMapping("/api/curriculum")
    List<CurriculumItem> curriculum(@RequestParam(value = "majorId", required = false) Long majorId);

}
