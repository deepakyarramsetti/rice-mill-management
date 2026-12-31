package com.ricemill.commercial.finance.rules;

import java.math.BigDecimal;

public final class FinanceRules {
    private FinanceRules() {}

    public static boolean allocationExceedsPayment(BigDecimal paymentAmount, BigDecimal alreadyAllocated,
                                                   BigDecimal newAllocation) {
        return alreadyAllocated.add(newAllocation).compareTo(paymentAmount) > 0;
    }

    public static BigDecimal outstanding(BigDecimal documentAmount, BigDecimal credits, BigDecimal allocations) {
        return documentAmount.subtract(credits).subtract(allocations).max(BigDecimal.ZERO);
    }

    public static int ageingBucket(int ageDays) {
        if (ageDays <= 30) return 0;
        if (ageDays <= 60) return 1;
        if (ageDays <= 90) return 2;
        return 3;
    }
}
