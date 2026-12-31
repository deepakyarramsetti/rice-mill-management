package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record PurchaseItem(long id, int lineNumber, long varietyId, BigDecimal expectedQuantityKg, BigDecimal rate,
                            String rateUnit, BigDecimal bagWeightKg, Long bagCount, BigDecimal finalWeightKg,
                            BigDecimal payableWeightKg, BigDecimal rateDeduction, BigDecimal baseAmount,
                            BigDecimal deductionAmount) {}
