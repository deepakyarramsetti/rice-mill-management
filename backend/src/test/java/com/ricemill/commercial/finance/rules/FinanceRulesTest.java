package com.ricemill.commercial.finance.rules;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FinanceRulesTest {
    @Test
    void allocationBudgetIncludesPreviouslyAllocatedAmounts() {
        BigDecimal payment = new BigDecimal("100.00");
        assertFalse(FinanceRules.allocationExceedsPayment(payment, new BigDecimal("40.00"), new BigDecimal("60.00")));
        assertTrue(FinanceRules.allocationExceedsPayment(payment, new BigDecimal("40.00"), new BigDecimal("60.01")));
    }

    @Test
    void invoiceOutstandingSubtractsReturnsAndReceiptsButNeverFallsBelowZero() {
        assertEquals(new BigDecimal("55.00"), FinanceRules.outstanding(
            new BigDecimal("100.00"), new BigDecimal("15.00"), new BigDecimal("30.00")));
        assertEquals(BigDecimal.ZERO, FinanceRules.outstanding(
            new BigDecimal("100.00"), new BigDecimal("15.00"), new BigDecimal("90.00")));
    }

    @Test
    void ageingBucketsUseInclusiveThirtyDayBoundaries() {
        assertEquals(0, FinanceRules.ageingBucket(0));
        assertEquals(0, FinanceRules.ageingBucket(30));
        assertEquals(1, FinanceRules.ageingBucket(31));
        assertEquals(1, FinanceRules.ageingBucket(60));
        assertEquals(2, FinanceRules.ageingBucket(61));
        assertEquals(2, FinanceRules.ageingBucket(90));
        assertEquals(3, FinanceRules.ageingBucket(91));
    }
}
