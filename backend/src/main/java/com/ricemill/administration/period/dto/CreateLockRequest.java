package com.ricemill.administration.period.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record CreateLockRequest(long millId, @NotNull LocalDate startsOn, @NotNull LocalDate endsOn,
                                @NotBlank String reason) {}
