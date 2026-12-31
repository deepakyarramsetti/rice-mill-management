package com.ricemill.procurement.purchase.rules;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PurchaseRulesTest {
    @Test
    void normalizesWeightsAndRejectsValuesOutsideDatabasePrecision() {
        assertThat(PurchaseRules.normalizeWeight(new BigDecimal("18500.12345"))).isEqualByComparingTo("18500.1235");
        assertThatThrownBy(() -> PurchaseRules.normalizeWeight(new BigDecimal("0.00001")))
            .isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> PurchaseRules.normalizeWeight(new BigDecimal("1000000000000000")))
            .isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void calculatesNetWeightWhenLoadedVehicleIsWeighedFirst() {
        BigDecimal net = PurchaseRules.netWeight(new BigDecimal("18500"), "LOADED",
            new BigDecimal("6500"), "EMPTY");

        assertThat(net).isEqualByComparingTo("12000.0000");
    }

    @Test
    void calculatesNetWeightWhenEmptyVehicleIsWeighedFirst() {
        BigDecimal net = PurchaseRules.netWeight(new BigDecimal("6500"), "EMPTY",
            new BigDecimal("18500"), "LOADED");

        assertThat(net).isEqualByComparingTo("12000.0000");
    }

    @Test
    void rejectsNegativeNetWeightAndDuplicateWeightTypes() {
        assertThatThrownBy(() -> PurchaseRules.netWeight(new BigDecimal("6500"), "LOADED",
            new BigDecimal("18500"), "EMPTY")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> PurchaseRules.netWeight(new BigDecimal("6500"), "EMPTY",
            new BigDecimal("7000"), "EMPTY")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void appliesConfiguredWeightAndQualityDeductions() {
        BigDecimal payable = PurchaseRules.payableWeight(new BigDecimal("12000"),
            new BigDecimal("100"), new BigDecimal("2.5"));

        assertThat(payable).isEqualByComparingTo("11602.5000");
    }

    @Test
    void computesConfiguredRateUnitsFromFinalPayableWeight() {
        assertThat(PurchaseRules.itemAmount(new BigDecimal("10000"), new BigDecimal("25"),
            "PER_QUINTAL", null)).isEqualByComparingTo("2500.0000");
        assertThat(PurchaseRules.itemAmount(new BigDecimal("7500"), new BigDecimal("1000"),
            "PER_BAG", new BigDecimal("75"))).isEqualByComparingTo("100000.0000");
        assertThat(PurchaseRules.ratePerKg(new BigDecimal("1000"), "PER_BAG",
            new BigDecimal("75"))).isEqualByComparingTo("13.33333333");
    }

    @Test
    void rejectsDeductionsThatExceedReceivedWeight() {
        assertThatThrownBy(() -> PurchaseRules.payableWeight(new BigDecimal("100"),
            new BigDecimal("101"), BigDecimal.ZERO)).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void calculatesBrokerCommissionByConfiguredBasis() {
        assertThat(PurchaseRules.brokerCommission(new BigDecimal("1000"), new BigDecimal("2"), "PER_KG"))
            .isEqualByComparingTo("2000.0000");
        assertThat(PurchaseRules.brokerCommission(new BigDecimal("1000"), new BigDecimal("250"), "PER_QUINTAL"))
            .isEqualByComparingTo("2500.0000");
        assertThat(PurchaseRules.brokerCommission(new BigDecimal("25000"), new BigDecimal("1.5"), "PERCENTAGE"))
            .isEqualByComparingTo("375.0000");
    }

    @Test
    void calculatesPurchaseChargeAmountsWithoutInventingValues() {
        assertThat(PurchaseRules.purchaseChargeAmount(new BigDecimal("12000"), new BigDecimal("300000"),
            new BigDecimal("2"), "PER_QUINTAL")).isEqualByComparingTo("240.0000");
        assertThat(PurchaseRules.purchaseChargeAmount(new BigDecimal("12000"), new BigDecimal("300000"),
            new BigDecimal("50"), "FIXED")).isEqualByComparingTo("50.0000");
        assertThat(PurchaseRules.purchaseChargeAmount(new BigDecimal("12000"), new BigDecimal("300000"),
            new BigDecimal("1.5"), "PERCENTAGE")).isEqualByComparingTo("4500.0000");
    }
}
