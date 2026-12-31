package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;

public record PurchaseBalance(long supplierId, BigDecimal payable) {}
