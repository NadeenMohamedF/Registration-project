package com.uni.registration.common;

import java.util.Map;

/** Unified error body used by every service: {"status": 400, "message": "...", "errors": {...}} */
public record ApiError(int status, String message, Map<String, String> errors) {
    public static ApiError of(int status, String message) {
        return new ApiError(status, message, Map.of());
    }
}
