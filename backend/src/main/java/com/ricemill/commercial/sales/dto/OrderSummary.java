package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record OrderSummary(long id, String orderNumber, String customerName, LocalDate orderDate,
                           String status, BigDecimal totalAmount, long invoiceCount) {}
