package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseSummary(long id, String expenseNumber, LocalDate expenseDate, String category,
                             BigDecimal amount, String paymentMode, String vendor, String description,
                             String remarks, Long productionBatchId, String productionBatchNumber) {}
