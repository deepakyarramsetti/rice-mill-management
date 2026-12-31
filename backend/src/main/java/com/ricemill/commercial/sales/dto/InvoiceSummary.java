package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record InvoiceSummary(long id, String invoiceNumber, LocalDate invoiceDate, String customerName,
                             BigDecimal totalAmount, String status, String dispatchNumber) {}
