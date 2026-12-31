package com.ricemill.operations.production.entity;

import java.math.BigDecimal;

public record LotStock(long id, long warehouseId, long varietyId, BigDecimal availableKg) {}
