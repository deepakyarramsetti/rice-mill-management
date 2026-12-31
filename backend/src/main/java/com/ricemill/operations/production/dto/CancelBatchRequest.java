package com.ricemill.operations.production.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelBatchRequest(@NotBlank @Size(max = 500) String reason) {}
