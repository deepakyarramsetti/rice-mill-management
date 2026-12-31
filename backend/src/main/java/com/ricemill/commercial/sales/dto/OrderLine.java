package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;

public record OrderLine(long id, long productId, String productCode, String productName, Long gradeId,
                        String gradeName, long warehouseId, String warehouseName, BigDecimal quantityKg,
                        BigDecimal dispatchedQuantityKg, BigDecimal ratePerKg, BigDecimal discountAmount,
                        String hsnCode, BigDecimal taxRate, BigDecimal taxableAmount,
                        BigDecimal taxAmount, BigDecimal lineTotal) {}
