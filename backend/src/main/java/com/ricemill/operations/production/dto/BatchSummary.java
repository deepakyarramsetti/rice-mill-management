package com.ricemill.operations.production.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BatchSummary(long id, String batchNumber, LocalDate productionDate, String status, String lotNumber,
                           String varietyName, BigDecimal paddyInputKg, BigDecimal totalOutputKg,
                           BigDecimal processLossKg, BigDecimal massBalanceDifferenceKg,
                           BigDecimal riceYieldPercent, BigDecimal byproductYieldPercent,
                           BigDecimal processLossPercent, BigDecimal totalCostAmount, long bagCount,
                           Long cmrAgreementId, BigDecimal cmrTargetOtrPercent, BigDecimal cmrActualOtrPercent) {}
