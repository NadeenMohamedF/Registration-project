package com.uni.schedule.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "course-service")
public interface CourseClient {
    record CourseView(Long id, String code, String name, int credits, boolean active) {}

    @GetMapping("/api/courses")
    List<CourseView> all();

    @GetMapping("/api/courses/{id}")
    CourseView getCourse(@PathVariable("id") Long id);
}
