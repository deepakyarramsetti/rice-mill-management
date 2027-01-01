package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelDispatchRequest(@NotBlank @Size(max = 500) String reason) {}
