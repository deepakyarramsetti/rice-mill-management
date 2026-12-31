package com.ricemill.commercial.sales.service;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

final class SalesTaxRuleSelector {
    private SalesTaxRuleSelector() {
    }

    static BigDecimal taxRate(List<MasterRecordEntity> rules, String productCode, LocalDate date) {
        return rules.stream()
            .filter(rule -> productCode.equals(text(rule.getDetails(), "productCode")))
            .filter(rule -> {
                LocalDate effectiveFrom = date(rule.getDetails(), "effectiveFrom");
                LocalDate effectiveTo = date(rule.getDetails(), "effectiveTo");
                return effectiveFrom != null && !effectiveFrom.isAfter(date)
                    && (effectiveTo == null || !effectiveTo.isBefore(date));
            })
            .max(Comparator.comparing((MasterRecordEntity rule) -> date(rule.getDetails(), "effectiveFrom"))
                .thenComparing(MasterRecordEntity::getId))
            .map(rule -> new BigDecimal(text(rule.getDetails(), "taxRate")).setScale(4, RoundingMode.HALF_UP))
            .orElse(BigDecimal.ZERO.setScale(4));
    }

    private static String text(Map<String, Object> details, String key) {
        Object value = details.get(key);
        return value == null ? null : value.toString();
    }

    private static LocalDate date(Map<String, Object> details, String key) {
        String value = text(details, key);
        return value == null || value.isBlank() || "null".equals(value) ? null : LocalDate.parse(value);
    }
}
