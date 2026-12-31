package com.ricemill.operations.production.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CmrBatchRequest(
    LocalDate productionDate,
    long cmrPaddyLotId,
    long inputWarehouseId,
    long outputWarehouseId,
    BigDecimal paddyInputKg,
    String productionLine,
    Long machineId,
    String operatorName,
    String startedAt,
    String remarks
) {}
