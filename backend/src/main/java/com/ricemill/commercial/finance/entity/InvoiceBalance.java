package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;

public record InvoiceBalance(long customerId, BigDecimal total, BigDecimal returns) {}
