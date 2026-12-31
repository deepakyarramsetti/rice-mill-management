package com.ricemill.commercial.sales.service;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SalesTaxRuleSelectorTest {
    @Test
    void selectsTaxRuleAtInclusiveEffectiveDateBounds() {
        MasterRecordEntity rule = new MasterRecordEntity(7, "TAX_RULE", "TAX-1", "Tax rule",
            Map.of("productCode", "RICE-1", "effectiveFrom", "2026-01-01",
                "effectiveTo", "2026-12-31", "taxRate", "5.0000"), true, 1);

        assertEquals(new BigDecimal("5.0000"),
            SalesTaxRuleSelector.taxRate(List.of(rule), "RICE-1", LocalDate.of(2026, 12, 31)));
    }

    @Test
    void returnsZeroWhenProductOrEffectivePeriodDoesNotMatch() {
        MasterRecordEntity rule = new MasterRecordEntity(7, "TAX_RULE", "TAX-1", "Tax rule",
            Map.of("productCode", "RICE-1", "effectiveFrom", "2026-01-01",
                "effectiveTo", "2026-06-30", "taxRate", "5.0000"), true, 1);

        assertEquals(new BigDecimal("0.0000"),
            SalesTaxRuleSelector.taxRate(List.of(rule), "RICE-2", LocalDate.of(2026, 5, 1)));
        assertEquals(new BigDecimal("0.0000"),
            SalesTaxRuleSelector.taxRate(List.of(rule), "RICE-1", LocalDate.of(2026, 7, 1)));
    }
}
