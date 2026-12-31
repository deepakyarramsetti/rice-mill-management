package com.ricemill.operations.production.rules;

import com.ricemill.operations.production.dto.OutputRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class ProductionRules {
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private ProductionRules() {}

    public static MassBalance calculate(BigDecimal inputKg, List<OutputRequest> outputs,
                                        BigDecimal processLossKg) {
        BigDecimal riceKg = BigDecimal.ZERO;
        BigDecimal byproductKg = BigDecimal.ZERO;
        BigDecimal totalOutputKg = BigDecimal.ZERO;
        for (OutputRequest output : outputs) {
            if (output == null || output.quantityKg() == null || output.quantityKg().signum() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Every measured output must have a positive weight.");
            }
            totalOutputKg = totalOutputKg.add(output.quantityKg());
            if ("RICE".equals(output.category())) riceKg = riceKg.add(output.quantityKg());
            if (List.of("HUSK", "BRAN", "BROKEN_RICE", "OTHER").contains(output.category())) {
                byproductKg = byproductKg.add(output.quantityKg());
            }
        }
        BigDecimal difference = inputKg.subtract(totalOutputKg).subtract(processLossKg);
        return new MassBalance(totalOutputKg, difference, percent(riceKg, inputKg),
            percent(byproductKg, inputKg), percent(processLossKg, inputKg));
    }

    public static BigDecimal tolerance(BigDecimal inputKg, BigDecimal toleranceKg, BigDecimal tolerancePercent) {
        BigDecimal configuredKg = toleranceKg == null ? BigDecimal.ZERO : toleranceKg.max(BigDecimal.ZERO);
        BigDecimal configuredPercent = tolerancePercent == null || tolerancePercent.signum() <= 0
            ? BigDecimal.ZERO : inputKg.multiply(tolerancePercent).divide(HUNDRED, 4, RoundingMode.HALF_UP);
        return configuredKg.max(configuredPercent);
    }

    private static BigDecimal percent(BigDecimal amount, BigDecimal input) {
        return amount.multiply(HUNDRED).divide(input, 4, RoundingMode.HALF_UP);
    }

    public record MassBalance(BigDecimal totalOutputKg, BigDecimal differenceKg, BigDecimal riceYieldPercent,
                              BigDecimal byproductYieldPercent, BigDecimal processLossPercent) {}
}
