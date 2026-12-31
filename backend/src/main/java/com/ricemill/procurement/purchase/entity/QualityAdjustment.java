package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record QualityAdjustment(BigDecimal ratePerKg, BigDecimal weightPercent, String matchedRulesJson) {}
