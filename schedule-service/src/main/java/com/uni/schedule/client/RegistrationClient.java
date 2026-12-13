package com.uni.schedule.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "registration-service")
public interface RegistrationClient {
    record EnrollmentView(Long id, Long studentId, Long sectionId, Long termId, Long courseId, int credits, String status) {}

    @PutMapping("/api/registrations/sections/{id}/retire")
    void retireSection(@PathVariable("id") Long id);

    @GetMapping("/api/enrollments")
    List<EnrollmentView> enrollments(@RequestParam("termId") Long termId, @RequestParam("courseId") Long courseId,
                                     @RequestParam("status") String status);
}
