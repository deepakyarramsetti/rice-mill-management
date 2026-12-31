package com.ricemill.operations.inventory.entity;

import java.math.BigDecimal;
import java.time.Instant;

public record PaddyStockView(long lotId, String lotNumber, long millId, long varietyId, String varietyCode,
                             String varietyName, long warehouseId, String warehouseName, BigDecimal quantityKg,
                             String lotStatus, long purchaseId, Instant receivedAt, BigDecimal unitCostPerKg) {}
