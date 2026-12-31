package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CmrBatchRequest(
    @NotNull LocalDate productionDate,
    @Positive long cmrPaddyLotId,
    @Positive long inputWarehouseId,
    @Positive long outputWarehouseId,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal paddyInputKg,
    @Size(max = 120) String productionLine,
    Long machineId,
    @NotBlank @Size(max = 120) String operatorName,
    String startedAt,
    @Size(max = 1000) String remarks
) {}
