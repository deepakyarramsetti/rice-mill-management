package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PurchaseItemRequest(long varietyId, BigDecimal expectedQuantityKg, BigDecimal rate,
                                  String rateUnit, BigDecimal bagWeightKg, Long bagCount,
                                  boolean rateConfirmed) {}
