package com.ricemill.reporting.registers.dto;

import java.math.BigDecimal;

public record RegisterTotals(
    long records,
    BigDecimal quantity,
    BigDecimal amount,
    BigDecimal openingQuantity,
    BigDecimal inwardQuantity,
    BigDecimal outwardQuantity,
    BigDecimal closingQuantity
) {
    public static RegisterTotals empty() {
        return new RegisterTotals(0, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }
}
