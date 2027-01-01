package com.ricemill.commercial.sales.service;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

public final class IndianAmountInWords {
    private static final String[] ONES = {
        "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
        "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
        "Seventeen", "Eighteen", "Nineteen"
    };
    private static final String[] TENS = {
        "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };
    private static final String[] SCALES = {
        "", "Thousand", "Lakh", "Crore", "Arab", "Kharab", "Neel", "Padma", "Shankh"
    };

    private IndianAmountInWords() {}

    public static String convert(BigDecimal amount) {
        if (amount == null) throw new IllegalArgumentException("Amount is required.");
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        BigInteger paiseTotal = rounded.abs().movePointRight(2).toBigIntegerExact();
        BigInteger[] rupeesAndPaise = paiseTotal.divideAndRemainder(BigInteger.valueOf(100));
        String rupees = indianNumber(rupeesAndPaise[0]);
        String paise = underThousand(rupeesAndPaise[1].intValue());
        String sign = rounded.signum() < 0 ? "Minus " : "";
        String paiseUnit = rupeesAndPaise[1].equals(BigInteger.ONE) ? " Paisa" : " Paise";
        return sign + rupees + (rupeesAndPaise[0].equals(BigInteger.ONE) ? " Rupee" : " Rupees")
            + (rupeesAndPaise[1].signum() == 0 ? " Only" : " and " + paise + paiseUnit + " Only");
    }

    private static String indianNumber(BigInteger number) {
        if (number.signum() == 0) return "Zero";
        List<Integer> groups = new ArrayList<>();
        groups.add(number.mod(BigInteger.valueOf(1000)).intValue());
        number = number.divide(BigInteger.valueOf(1000));
        while (number.signum() > 0) {
            groups.add(number.mod(BigInteger.valueOf(100)).intValue());
            number = number.divide(BigInteger.valueOf(100));
        }
        if (groups.size() > SCALES.length) throw new IllegalArgumentException("Amount exceeds supported Indian number scale.");
        List<String> parts = new ArrayList<>();
        for (int i = groups.size() - 1; i >= 0; i--) {
            if (groups.get(i) > 0) {
                parts.add(underThousand(groups.get(i)) + (i == 0 ? "" : " " + SCALES[i]));
            }
        }
        return String.join(" ", parts);
    }

    private static String underThousand(int value) {
        if (value < 20) return ONES[value];
        if (value < 100) {
            return TENS[value / 10] + (value % 10 == 0 ? "" : " " + ONES[value % 10]);
        }
        return ONES[value / 100] + " Hundred" + (value % 100 == 0 ? "" : " " + underThousand(value % 100));
    }
}
