package com.ricemill.operations.production.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateBatchRequest(
    @NotNull LocalDate productionDate,
    @Positive long paddyLotId,
    @Positive long inputWarehouseId,
    @Positive long outputWarehouseId,
    @NotNull @Positive BigDecimal paddyInputKg,
    @Size(max = 120) String productionLine,
    Long machineId,
    @NotBlank @Size(max = 120) String operatorName,
    String startedAt,
    @Size(max = 1000) String remarks
) {}
