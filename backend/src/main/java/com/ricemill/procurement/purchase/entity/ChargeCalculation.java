package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;

public record ChargeCalculation(long id, String rateBasis, String borneBy, BigDecimal rate) {}
