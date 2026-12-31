package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record InvoiceLineForReturn(long id, long productId, long warehouseId, BigDecimal quantity,
                                    BigDecimal unitCost, BigDecimal taxable, BigDecimal cgst, BigDecimal sgst,
                                    BigDecimal igst, BigDecimal totalAmount) {}
