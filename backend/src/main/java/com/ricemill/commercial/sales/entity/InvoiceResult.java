package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record InvoiceResult(long id, String invoiceNumber, BigDecimal totalAmount) {}
