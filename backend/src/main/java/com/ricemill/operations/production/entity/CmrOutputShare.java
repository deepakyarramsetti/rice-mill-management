package com.ricemill.operations.production.entity;

import java.math.BigDecimal;

public record CmrOutputShare(long productId, BigDecimal quantityKg, BigDecimal costAmount,
                              BigDecimal clientPercent) {}
