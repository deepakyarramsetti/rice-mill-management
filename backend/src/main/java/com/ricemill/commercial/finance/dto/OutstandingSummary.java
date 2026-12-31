package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;

public record OutstandingSummary(long id, String code, String name, BigDecimal balance) {}
