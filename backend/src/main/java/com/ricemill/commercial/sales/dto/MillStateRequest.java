package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record MillStateRequest(@NotBlank @Pattern(regexp = "(0[1-9]|[12][0-9]|3[0-8])") String stateCode) {}
