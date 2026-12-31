package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PurchaseChargeDto(String code, String name, String rateBasis, String borneBy,
                                BigDecimal rate, BigDecimal amount) {}
