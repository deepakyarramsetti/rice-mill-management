package com.ricemill.common.response;

import java.time.Instant;
import java.util.Map;

public record ApiError(boolean success, String errorCode, String message, Map<String, String> fieldErrors, Instant timestamp) {
}
