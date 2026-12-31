package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record QualityData(Long gradeId, BigDecimal moisturePercent, BigDecimal rateDeductionPerKg,
                           BigDecimal weightDeductionPercent) {}
