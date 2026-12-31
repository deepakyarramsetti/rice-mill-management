package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record WeighmentRequest(BigDecimal weightKg, String weightType, String remarks) {}
