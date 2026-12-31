package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;

public record InvoiceDetailLine(long id, String productCode, String productName, long warehouseId,
                                String warehouseName, String hsnCode, BigDecimal quantityKg, BigDecimal ratePerKg,
                                BigDecimal discountAmount, BigDecimal taxableAmount, BigDecimal taxRate,
                                BigDecimal cgstRate, BigDecimal sgstRate, BigDecimal igstRate,
                                BigDecimal cgstAmount, BigDecimal sgstAmount, BigDecimal igstAmount,
                                BigDecimal lineTotal, BigDecimal returnableQuantityKg) {}
