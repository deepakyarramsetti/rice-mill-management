package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CustomerReceipt(String number, long customerId, LocalDate receiptDate, BigDecimal amount) {}
