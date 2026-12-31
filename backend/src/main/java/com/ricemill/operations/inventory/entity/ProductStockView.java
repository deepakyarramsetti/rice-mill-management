package com.ricemill.operations.inventory.entity;

import java.math.BigDecimal;

public record ProductStockView(long itemId, String itemCode, String itemName, long warehouseId,
                               String warehouseName, BigDecimal quantityKg, BigDecimal unitCostPerKg) {}
