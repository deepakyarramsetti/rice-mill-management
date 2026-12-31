package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;

public record PaddyStockSummary(long warehouseId, String warehouseCode, String warehouseName, long varietyId,
                                String varietyCode, String varietyName, long lotId, String lotNumber,
                                BigDecimal quantityKg) {}
