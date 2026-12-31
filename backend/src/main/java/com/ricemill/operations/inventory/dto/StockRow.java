package com.ricemill.operations.inventory.dto;

import java.math.BigDecimal;

public record StockRow(String inventoryType, long itemId, String itemCode, String itemName, Long lotId,
                       String lotNumber, long warehouseId, String warehouseName, BigDecimal quantity,
                       String unit, BigDecimal unitCostPerKg, BigDecimal stockValue) {}
