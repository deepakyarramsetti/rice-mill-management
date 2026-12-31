package com.ricemill.operations.production.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record BatchDetail(
    long id, String batchNumber, LocalDate productionDate, String status, Long paddyLotId,
    String lotNumber, String varietyName, long inputWarehouseId, String inputWarehouseName,
    long outputWarehouseId, String outputWarehouseName, BigDecimal paddyInputKg, String productionLine,
    Long machineId, String machineName, String operatorName, Instant startedAt, Instant endedAt, String remarks,
    BigDecimal processLossKg, BigDecimal totalOutputKg, BigDecimal massBalanceDifferenceKg,
    BigDecimal toleranceKg, BigDecimal riceYieldPercent, BigDecimal byproductYieldPercent,
    BigDecimal processLossPercent, String costAllocationMethod, BigDecimal paddyCostAmount,
    BigDecimal expenseCostAmount, BigDecimal totalCostAmount, String toleranceReviewReason,
    Instant createdAt, Instant completedAt, List<Output> outputs, List<Expense> expenses,
    Long cmrPaddyLotId, Long cmrAgreementId, BigDecimal cmrTargetOtrPercent, BigDecimal cmrActualOtrPercent
) {
    public BatchDetail withLines(List<Output> outputLines, List<Expense> expenseLines) {
        return new BatchDetail(id, batchNumber, productionDate, status, paddyLotId, lotNumber, varietyName,
            inputWarehouseId, inputWarehouseName, outputWarehouseId, outputWarehouseName, paddyInputKg,
            productionLine, machineId, machineName, operatorName, startedAt, endedAt, remarks, processLossKg,
            totalOutputKg, massBalanceDifferenceKg, toleranceKg, riceYieldPercent, byproductYieldPercent,
            processLossPercent, costAllocationMethod, paddyCostAmount, expenseCostAmount, totalCostAmount,
            toleranceReviewReason, createdAt, completedAt, outputLines, expenseLines,
            cmrPaddyLotId, cmrAgreementId, cmrTargetOtrPercent, cmrActualOtrPercent);
    }
}
