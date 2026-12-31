package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;

public record AgeingSummary(long id, String code, String name, BigDecimal days0To30, BigDecimal days31To60,
                            BigDecimal days61To90, BigDecimal days90Plus) {}
