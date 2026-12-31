package com.ricemill.operations.inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TransferRequest(
    @NotBlank String inventoryType,
    @Positive long itemId,
    Long lotId,
    @Positive long sourceWarehouseId,
    @Positive long destinationWarehouseId,
    BigDecimal quantityKg,
    Long quantityPieces,
    @NotNull LocalDate effectiveDate,
    @NotBlank @Size(max = 500) String reason
) {}
