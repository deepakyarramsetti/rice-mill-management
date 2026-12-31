package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record WeighmentUpdateRequest(BigDecimal weightKg, String reason) {}
