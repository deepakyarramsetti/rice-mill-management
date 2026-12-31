package com.ricemill.procurement.purchase.rules;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class PurchaseRules {
    private PurchaseRules() {}

    public static BigDecimal normalizeWeight(BigDecimal weightKg) {
        if (weightKg == null || weightKg.signum() <= 0
            || weightKg.scale() > 19 || weightKg.precision() - weightKg.scale() > 15) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Weight must be positive and fit within the supported kilogram precision.");
        }
        BigDecimal normalized = weightKg.setScale(4, RoundingMode.HALF_UP);
        if (normalized.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Weight must remain positive at four decimal places.");
        }
        return normalized;
    }

    public static BigDecimal netWeight(BigDecimal firstWeight, String firstType, BigDecimal secondWeight, String secondType) {
        if (firstWeight == null || secondWeight == null || firstWeight.signum() <= 0 || secondWeight.signum() <= 0
            || firstType == null || secondType == null || firstType.equals(secondType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Two positive weighments with opposite loaded/empty types are required.");
        }
        BigDecimal gross = "LOADED".equals(firstType) ? firstWeight : secondWeight;
        BigDecimal tare = "EMPTY".equals(firstType) ? firstWeight : secondWeight;
        BigDecimal net = gross.subtract(tare);
        if (net.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Gross weight cannot be less than tare weight.");
        }
        return net.setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal payableWeight(BigDecimal receivedWeight, BigDecimal weightDeductionKg,
                                   BigDecimal qualityDeductionPercent) {
        if (receivedWeight == null || weightDeductionKg == null || qualityDeductionPercent == null
            || receivedWeight.signum() < 0 || weightDeductionKg.signum() < 0
            || qualityDeductionPercent.signum() < 0 || qualityDeductionPercent.compareTo(BigDecimal.valueOf(100)) >= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Weight and deduction values are invalid.");
        }
        BigDecimal afterConfiguredDeduction = receivedWeight.subtract(weightDeductionKg);
        if (afterConfiguredDeduction.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Configured bag, gunny, and quality deductions exceed the received weight.");
        }
        return afterConfiguredDeduction
            .multiply(BigDecimal.ONE.subtract(qualityDeductionPercent.movePointLeft(2)))
            .setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal itemAmount(BigDecimal payableWeight, BigDecimal rate, String rateUnit, BigDecimal bagWeightKg) {
        if (payableWeight == null || rate == null || payableWeight.signum() < 0 || rate.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payable weight and rate must be non-negative.");
        }
        BigDecimal multiplier = switch (rateUnit) {
            case "PER_KG" -> payableWeight;
            case "PER_QUINTAL" -> payableWeight.movePointLeft(2);
            case "PER_BAG" -> {
                if (bagWeightKg == null || bagWeightKg.signum() <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A configured bag weight is required for per-bag rates.");
                }
                yield payableWeight.divide(bagWeightKg, 8, RoundingMode.HALF_UP);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported purchase rate unit.");
        };
        return multiplier.multiply(rate).setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal ratePerKg(BigDecimal rate, String rateUnit, BigDecimal bagWeightKg) {
        return switch (rateUnit) {
            case "PER_KG" -> rate;
            case "PER_QUINTAL" -> rate.movePointLeft(2);
            case "PER_BAG" -> {
                if (bagWeightKg == null || bagWeightKg.signum() <= 0) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A configured bag weight is required for per-bag rates.");
                }
                yield rate.divide(bagWeightKg, 8, RoundingMode.HALF_UP);
            }
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported purchase rate unit.");
        };
    }

    public static BigDecimal brokerCommission(BigDecimal basisAmount, BigDecimal rate, String basis) {
        if (basisAmount == null || rate == null || basisAmount.signum() < 0 || rate.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Broker commission inputs must be non-negative.");
        }
        BigDecimal amount = switch (basis) {
            case "PER_KG" -> basisAmount.multiply(rate);
            case "PER_QUINTAL" -> basisAmount.movePointLeft(2).multiply(rate);
            case "PERCENTAGE" -> basisAmount.multiply(rate).movePointLeft(2);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported broker commission basis.");
        };
        return amount.setScale(4, RoundingMode.HALF_UP);
    }

    public static BigDecimal purchaseChargeAmount(BigDecimal weightKg, BigDecimal baseAmount,
                                                   BigDecimal rate, String rateBasis) {
        if (weightKg == null || baseAmount == null || rate == null
            || weightKg.signum() < 0 || baseAmount.signum() < 0 || rate.signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Purchase charge weight, base amount, and rate must be non-negative.");
        }
        BigDecimal amount = switch (rateBasis) {
            case "FIXED" -> rate;
            case "PER_KG" -> weightKg.multiply(rate);
            case "PER_QUINTAL" -> weightKg.movePointLeft(2).multiply(rate);
            case "PERCENTAGE" -> baseAmount.multiply(rate).movePointLeft(2);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "A selected purchase charge has an unsupported rate basis.");
        };
        return amount.setScale(4, RoundingMode.HALF_UP);
    }

}
