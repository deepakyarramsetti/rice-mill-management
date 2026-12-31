package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record CalculatedItem(PurchaseItem item, BigDecimal receivedKg, BigDecimal payableKg,
                              BigDecimal configuredDeductionKg, BigDecimal rateDeductionPerKg,
                              BigDecimal baseAmount, BigDecimal qualityDeductionAmount) {}
