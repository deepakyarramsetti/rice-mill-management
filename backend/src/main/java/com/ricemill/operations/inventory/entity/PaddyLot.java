package com.ricemill.operations.inventory.entity;

import java.math.BigDecimal;

public record PaddyLot(long id, long varietyId, String status, BigDecimal unitCostPerKg) {}
