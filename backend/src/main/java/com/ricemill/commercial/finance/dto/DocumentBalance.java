package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DocumentBalance(long id, String documentNumber, LocalDate documentDate,
                              BigDecimal originalAmount, BigDecimal outstandingAmount) {}
