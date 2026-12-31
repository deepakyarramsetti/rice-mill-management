package com.ricemill.common.exception;

import com.ricemill.common.response.ApiError;
import com.ricemill.administration.masters.MasterDataValidationException;
import java.time.Instant;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<ApiError> handleStatus(ResponseStatusException exception) {
        HttpStatus status = HttpStatus.valueOf(exception.getStatusCode().value());
        return ResponseEntity.status(status).body(new ApiError(false, status.name(), exception.getReason(), Map.of(), Instant.now()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException exception) {
        Map<String, String> fields = exception.getBindingResult().getFieldErrors().stream()
            .collect(Collectors.toMap(error -> error.getField(), error -> error.getDefaultMessage(), (first, ignored) -> first));
        return ResponseEntity.badRequest().body(new ApiError(false, "VALIDATION_FAILED", "Request validation failed.", fields, Instant.now()));
    }

    @ExceptionHandler(MasterDataValidationException.class)
    ResponseEntity<ApiError> handleMasterValidation(MasterDataValidationException exception) {
        return ResponseEntity.badRequest().body(new ApiError(false, "VALIDATION_FAILED",
            exception.getMessage(), exception.fieldErrors(), Instant.now()));
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> handleForbidden(AccessDeniedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(new ApiError(false, "FORBIDDEN", "You do not have permission to perform this action.", Map.of(), Instant.now()));
    }
}
