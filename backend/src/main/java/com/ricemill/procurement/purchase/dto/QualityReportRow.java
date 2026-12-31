package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record QualityReportRow(long id, String purchaseNumber, LocalDate purchaseDate, String supplierCode,
                               String supplierName, String vehicleNumber, String decision,
                               BigDecimal moisturePercent, BigDecimal foreignMaterialPercent,
                               BigDecimal damagedGrainPercent, String gradeCode, String inspectorName,
                               BigDecimal rateDeductionPerKg,
                               BigDecimal weightDeductionPercent, String matchedRules, String lotNumbers,
                               Instant inspectedAt) {}
