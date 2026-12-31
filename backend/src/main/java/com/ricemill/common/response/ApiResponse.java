package com.ricemill.common.response;

import java.time.Instant;
import java.util.Map;

public record ApiResponse<T>(boolean success, T data, String errorCode, String message,
                             Map<String, String> fieldErrors, Instant timestamp) {
    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(true, data, null, null, Map.of(), Instant.now());
    }
}
