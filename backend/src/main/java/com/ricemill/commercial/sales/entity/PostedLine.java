package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record PostedLine(long orderLineId, long productId, long warehouseId, String hsnCode,
                          BigDecimal quantity, BigDecimal rate, BigDecimal discount, BigDecimal taxable,
                          BigDecimal taxRate, BigDecimal cgstRate, BigDecimal sgstRate, BigDecimal igstRate,
                          BigDecimal cgst, BigDecimal sgst, BigDecimal igst, BigDecimal unitCost) {}
