package com.uni.schedule.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

@FeignClient(name = "fee-service")
public interface FeeClient {
    record PaidStatusRequest(Long termId, List<Long> studentIds) {}
    record PaidStatusResponse(Long termId, Map<Long, Boolean> paid) {}

    @PostMapping("/api/fees/paid-status")
    PaidStatusResponse paidStatus(@RequestBody PaidStatusRequest r);
}
