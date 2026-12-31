package com.ricemill.administration.masters.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.Map;

public record MasterRecordRequest(
    @NotBlank @Pattern(regexp = "[A-Za-z0-9][A-Za-z0-9._/-]{0,31}") String code,
    @NotBlank @jakarta.validation.constraints.Size(max = 160) String name,
    @NotNull Map<String, Object> details,
    @NotNull Boolean active,
    @NotNull @jakarta.validation.constraints.Min(0) Integer version
) {}
