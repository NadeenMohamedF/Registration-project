package com.uni.grade.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@FeignClient(name = "registration-service")
public interface RegistrationClient {
    record EnrollmentView(Long id, Long studentId, Long sectionId, Long termId, Long courseId, int credits, String status) {}

    @GetMapping("/api/enrollments")
    List<EnrollmentView> enrollments(@RequestParam("termId") Long termId, @RequestParam("status") String status);
}
