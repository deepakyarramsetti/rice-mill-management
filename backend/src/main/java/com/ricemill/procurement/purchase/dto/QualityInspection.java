package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record QualityInspection(String decision, String rejectionReason, BigDecimal moisturePercent,
                                BigDecimal foreignMaterialPercent, BigDecimal damagedGrainPercent,
                                Long gradeId, BigDecimal rateDeductionPerKg, BigDecimal weightDeductionPercent,
                                String matchedRules, String remarks, Instant inspectedAt, String inspectorName) {}
