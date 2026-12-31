package com.ricemill.operations.production.rules;

import com.ricemill.operations.production.service.ProductionService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductionRulesTest {
    @Test
    void calculatesMeasuredYieldsAndSignedMassBalanceWithoutAdjustingWeights() {
        ProductionRules.MassBalance result = ProductionRules.calculate(new BigDecimal("10000"),
            List.of(output("RICE", "6500"), output("HUSK", "2000"), output("BRAN", "800"),
                output("BROKEN_RICE", "400")), new BigDecimal("300"));

        assertThat(result.totalOutputKg()).isEqualByComparingTo("9700");
        assertThat(result.differenceKg()).isEqualByComparingTo("0");
        assertThat(result.riceYieldPercent()).isEqualByComparingTo("65.0000");
        assertThat(result.byproductYieldPercent()).isEqualByComparingTo("32.0000");
        assertThat(result.processLossPercent()).isEqualByComparingTo("3.0000");
    }

    @Test
    void toleranceUsesTheLargerConfiguredKgOrPercentageLimit() {
        assertThat(ProductionRules.tolerance(new BigDecimal("10000"), new BigDecimal("20"),
            new BigDecimal("0.5"))).isEqualByComparingTo("50.0000");
        assertThat(ProductionRules.tolerance(new BigDecimal("10000"), new BigDecimal("75"),
            new BigDecimal("0.5"))).isEqualByComparingTo("75");
    }

    @Test
    void rejectsNonPositiveMeasuredOutputInsteadOfMaskingIt() {
        assertThatThrownBy(() -> ProductionRules.calculate(new BigDecimal("100"),
            List.of(output("RICE", "0")), BigDecimal.ZERO))
            .isInstanceOf(ResponseStatusException.class);
    }

    private static com.ricemill.operations.production.dto.OutputRequest output(String category, String quantity) {
        return new com.ricemill.operations.production.dto.OutputRequest(category, 1, new BigDecimal(quantity),
            null, null, null, null, null);
    }
}
