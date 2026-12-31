package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record CommissionRule(String basis, BigDecimal rate) {}
