package com.ricemill.commercial.sales.service;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SalesTaxTest {
    @Test
    void splitsIntraStateTaxEquallyBetweenCgstAndSgst() {
        BigDecimal[] tax = SalesService.splitTax(new BigDecimal("5.0000"), new BigDecimal("5.0000"), true);

        assertEquals(new BigDecimal("2.5000"), tax[0]);
        assertEquals(new BigDecimal("2.5000"), tax[1]);
        assertEquals(BigDecimal.ZERO.setScale(4), tax[2]);
        assertEquals(new BigDecimal("2.5000"), tax[3]);
        assertEquals(new BigDecimal("2.5000"), tax[4]);
        assertEquals(BigDecimal.ZERO.setScale(4), tax[5]);
    }

    @Test
    void appliesInterStateTaxAsIgst() {
        BigDecimal[] tax = SalesService.splitTax(new BigDecimal("18.0000"), new BigDecimal("18.0000"), false);

        assertEquals(BigDecimal.ZERO.setScale(4), tax[0]);
        assertEquals(BigDecimal.ZERO.setScale(4), tax[1]);
        assertEquals(new BigDecimal("18.0000"), tax[2]);
        assertEquals(BigDecimal.ZERO.setScale(4), tax[3]);
        assertEquals(BigDecimal.ZERO.setScale(4), tax[4]);
        assertEquals(new BigDecimal("18.0000"), tax[5]);
    }
}
