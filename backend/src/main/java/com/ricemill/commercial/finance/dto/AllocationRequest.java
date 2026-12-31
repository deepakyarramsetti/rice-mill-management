package com.ricemill.commercial.finance.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record AllocationRequest(@Positive long documentId, @NotNull @Positive BigDecimal amount) {}
