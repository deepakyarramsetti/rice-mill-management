package com.ricemill.operations.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record AdjustmentRequest(
    @NotBlank String inventoryType,
    @Positive long itemId,
    Long lotId,
    @Positive long warehouseId,
    BigDecimal countedQuantityKg,
    Long countedPieces,
    BigDecimal unitCostPerKg,
    @NotNull LocalDate effectiveDate,
    @NotBlank @Size(max = 500) String reason
) {}
