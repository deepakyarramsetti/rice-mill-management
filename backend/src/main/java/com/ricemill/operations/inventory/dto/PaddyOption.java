package com.ricemill.operations.inventory.dto;

import java.math.BigDecimal;

public record PaddyOption(long lotId, long itemId, String itemCode, String itemName,
                          long warehouseId, String warehouseName, BigDecimal quantityKg) {}
