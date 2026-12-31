package com.ricemill.procurement.cmr.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;

public final class CmrRules {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private CmrRules() {}

    public static EntitlementSplit split(BigDecimal totalKg, BigDecimal clientPercent) {
        if (totalKg == null || totalKg.signum() < 0 || clientPercent == null
            || clientPercent.signum() < 0 || clientPercent.compareTo(HUNDRED) > 0) {
            throw new IllegalArgumentException("Output quantity and entitlement percentage are invalid.");
        }
        BigDecimal clientKg = totalKg.multiply(clientPercent).divide(HUNDRED, 4, RoundingMode.HALF_UP);
        return new EntitlementSplit(clientKg, totalKg.subtract(clientKg));
    }

    public static BigDecimal actualOtr(BigDecimal riceKg, BigDecimal inputKg) {
        if (riceKg == null || riceKg.signum() < 0 || inputKg == null || inputKg.signum() <= 0) {
            throw new IllegalArgumentException("Rice output must be non-negative and paddy input must be positive.");
        }
        return riceKg.multiply(HUNDRED).divide(inputKg, 4, RoundingMode.HALF_UP);
    }

    public record EntitlementSplit(BigDecimal clientKg, BigDecimal millKg) {}
}
