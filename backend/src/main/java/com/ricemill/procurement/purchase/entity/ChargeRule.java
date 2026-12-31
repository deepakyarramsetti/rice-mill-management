package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record ChargeRule(long id, String code, String name, String rateBasis, BigDecimal rate, String borneBy) {}
