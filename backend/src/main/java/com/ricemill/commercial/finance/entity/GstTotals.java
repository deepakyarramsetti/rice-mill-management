package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;

public record GstTotals(long lineCount, BigDecimal taxableAmount, BigDecimal cgstAmount,
                 BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal totalAmount) {}
