package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PaddyLotDto(long id, String lotNumber, long purchaseItemId, long varietyId, String varietyCode,
                          String varietyName, long warehouseId, String warehouseCode, String warehouseName,
                          BigDecimal receivedQuantityKg, BigDecimal availableQuantityKg,
                          BigDecimal reservedQuantityKg, BigDecimal consumedQuantityKg, String status) {}
