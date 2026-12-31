package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PurchaseItemDto(int lineNumber, long varietyId, String varietyCode, String varietyName,
                              BigDecimal expectedQuantityKg, BigDecimal rate, String rateUnit,
                              BigDecimal bagWeightKg, Long bagCount, BigDecimal finalWeightKg,
                              BigDecimal payableWeightKg, BigDecimal rateDeduction, BigDecimal baseAmount,
                              BigDecimal deductionAmount) {}
