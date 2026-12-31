package com.ricemill.operations.production.dto;

public record PackagingStockOption(long packagingId, long warehouseId, String packagingName,
                                   String warehouseName, long pieces) {}
