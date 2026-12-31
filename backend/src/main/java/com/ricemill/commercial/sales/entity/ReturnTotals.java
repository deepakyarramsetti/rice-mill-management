package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record ReturnTotals(BigDecimal quantity, BigDecimal taxable, BigDecimal cgst, BigDecimal sgst,
                            BigDecimal igst, BigDecimal total) {}
