package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record SupplierPayment(String number, long supplierId, LocalDate paymentDate, BigDecimal amount) {}
