package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CashBookEntry(long id, LocalDate entryDate, String entryType, String reference,
                            String partyName, String paymentMode, BigDecimal debit, BigDecimal credit) {}
