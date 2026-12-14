package com.uni.fee.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDate;
import java.util.List;

@FeignClient(name = "schedule-service")
public interface ScheduleClient {
    record Term(Long id, LocalDate startDate) {}

    @GetMapping("/api/terms")
    List<Term> terms();
}
