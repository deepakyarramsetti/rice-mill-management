package com.ricemill.operations.inventory.entity;

public record PackagingStockView(long itemId, String itemCode, String itemName, long warehouseId,
                                 String warehouseName, long pieces) {}
