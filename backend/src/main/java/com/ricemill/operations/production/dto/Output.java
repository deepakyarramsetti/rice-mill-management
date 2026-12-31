package com.ricemill.operations.production.dto;

import java.math.BigDecimal;

public record Output(long id, String category, long productId, String productCode, String productName,
                     BigDecimal quantityKg, Long gradeId, String gradeName, long bagCount,
                     Long bagTypeId, String bagTypeName, long packagingPieces, BigDecimal nrvPerKg,
                     BigDecimal allocatedCost, BigDecimal unitCost) {}
