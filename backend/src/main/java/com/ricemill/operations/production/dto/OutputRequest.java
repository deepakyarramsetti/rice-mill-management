package com.ricemill.operations.production.dto;

import java.math.BigDecimal;

public record OutputRequest(
    String category,
    long productId,
    BigDecimal quantityKg,
    Long gradeId,
    Long bagCount,
    Long packagingId,
    Long packagingPieces,
    BigDecimal nrvPerKg
) {}
