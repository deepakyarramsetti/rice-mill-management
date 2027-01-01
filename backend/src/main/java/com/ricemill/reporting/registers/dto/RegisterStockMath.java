package com.ricemill.reporting.registers.dto;

import java.math.BigDecimal;

public final class RegisterStockMath {
    private RegisterStockMath() {}

    public static BigDecimal closing(BigDecimal opening, BigDecimal inward, BigDecimal outward) {
        return opening.add(inward).subtract(outward);
    }
}
