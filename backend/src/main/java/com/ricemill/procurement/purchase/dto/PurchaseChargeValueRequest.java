package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PurchaseChargeValueRequest(String code, BigDecimal rate, boolean confirmed,
                                         String confirmationReason) {}
