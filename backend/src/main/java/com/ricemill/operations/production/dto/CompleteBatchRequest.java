package com.ricemill.operations.production.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record CompleteBatchRequest(
    @NotNull BigDecimal processLossKg,
    @NotNull String costAllocationMethod,
    @Size(max = 500) String toleranceReviewReason
) {}
