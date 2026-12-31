package com.ricemill.commercial.finance.entity;

import java.math.BigDecimal;

public record CommissionBalance(long brokerId, BigDecimal amount) {}
