package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record QualityInspectionRequest(BigDecimal moisturePercent, BigDecimal foreignMaterialPercent,
                                       BigDecimal damagedGrainPercent, Long gradeId, String remarks,
                                       BigDecimal overrideRateDeductionPerKg,
                                       BigDecimal overrideWeightDeductionPercent,
                                       String overrideReason) {}
