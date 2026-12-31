package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record QualityRuleRequest(String code, String name, String metric, BigDecimal minimumValue,
                                 BigDecimal maximumValue, String effectType, BigDecimal effectValue) {}
