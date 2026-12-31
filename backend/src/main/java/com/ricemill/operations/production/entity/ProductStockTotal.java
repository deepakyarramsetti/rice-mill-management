package com.ricemill.operations.production.entity;

import java.math.BigDecimal;

public record ProductStockTotal(long productId, BigDecimal quantityKg, BigDecimal costAmount) {}
