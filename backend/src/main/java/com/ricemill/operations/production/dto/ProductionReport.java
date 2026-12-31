package com.ricemill.operations.production.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ProductionReport(LocalDate productionDate, String machineName, long batchCount,
                               BigDecimal paddyInputKg, BigDecimal totalOutputKg,
                               BigDecimal averageRiceYieldPercent, BigDecimal averageByproductYieldPercent,
                               BigDecimal averageProcessLossPercent, BigDecimal totalBatchCost) {}
