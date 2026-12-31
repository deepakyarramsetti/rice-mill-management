package com.ricemill.operations.inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LedgerRow(String inventoryType, long itemId, String itemCode, String itemName, Long lotId,
                        String lotNumber, long warehouseId, String warehouseName, String transactionType,
                        BigDecimal quantityDelta, String unit, BigDecimal unitCostPerKg, String referenceNumber,
                        String reason, LocalDate effectiveDate) {}
