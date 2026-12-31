package com.ricemill.procurement.cmr.rules;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CmrRulesTest {
    @Test
    void splitsClientAndMillEntitlementsWithoutLosingMeasuredQuantity() {
        CmrRules.EntitlementSplit split = CmrRules.split(new BigDecimal("123.4567"), new BigDecimal("37.5"));

        assertThat(split.clientKg()).isEqualByComparingTo("46.2963");
        assertThat(split.millKg()).isEqualByComparingTo("77.1604");
        assertThat(split.clientKg().add(split.millKg())).isEqualByComparingTo("123.4567");
    }

    @Test
    void calculatesActualOutturnFromMeasuredRiceAndPaddyInput() {
        assertThat(CmrRules.actualOtr(new BigDecimal("6500"), new BigDecimal("10000")))
            .isEqualByComparingTo("65.0000");
    }

    @Test
    void rejectsInvalidEntitlementsAndOutturnInputs() {
        assertThatThrownBy(() -> CmrRules.split(new BigDecimal("10"), new BigDecimal("101")))
            .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> CmrRules.actualOtr(new BigDecimal("10"), BigDecimal.ZERO))
            .isInstanceOf(IllegalArgumentException.class);
    }
}
