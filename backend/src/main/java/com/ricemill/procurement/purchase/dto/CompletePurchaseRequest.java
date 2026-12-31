package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.util.Map;

public record CompletePurchaseRequest(Map<Integer, BigDecimal> lineWeightsKg) {}
