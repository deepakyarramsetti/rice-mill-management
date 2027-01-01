package com.ricemill.commercial.sales.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class IndianAmountInWordsTest {
    @Test
    void spellsIndianGroupsAndPaise() {
        assertEquals("Twelve Crore Thirty Four Lakh Fifty Six Thousand Seven Hundred Eighty Nine Rupees and Fifty Six Paise Only",
            IndianAmountInWords.convert(new BigDecimal("123456789.56")));
    }

    @Test
    void handlesZeroPaiseAndRoundedPaise() {
        assertEquals("One Rupee Only", IndianAmountInWords.convert(new BigDecimal("1.00")));
        assertEquals("One Rupee and One Paisa Only", IndianAmountInWords.convert(new BigDecimal("1.005")));
    }
}
