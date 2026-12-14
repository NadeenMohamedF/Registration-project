package com.uni.registration.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;

@FeignClient(name = "schedule-service")
public interface ScheduleClient {
    record SectionView(Long id, Long termId, Long courseId, String courseCode, String courseName, int credits,
                       int groupNumber, String dayOfWeek, String startTime, String endTime, String hall,
                       String instructor, int capacity) {}
    record TermView(Long id, String name, String status, LocalDateTime registrationDeadline,
                    LocalDateTime dropDeadline, LocalDateTime groupChangeDeadline) {}
    record WindowView(Long id, Long termId, int level, LocalDateTime opensAt, LocalDateTime closesAt) {}

    @GetMapping("/api/sections/{id}")
    SectionView section(@PathVariable("id") Long id);

    @GetMapping("/api/sections")
    List<SectionView> sections(@RequestParam("termId") Long termId);

    @GetMapping("/api/terms/{id}")
    TermView term(@PathVariable("id") Long id);

    @GetMapping("/api/registration-windows")
    List<WindowView> windows(@RequestParam("termId") Long termId);
}
