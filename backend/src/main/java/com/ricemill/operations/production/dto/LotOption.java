package com.ricemill.operations.production.dto;

import java.math.BigDecimal;

public record LotOption(long id, String lotNumber, long warehouseId, String varietyName, String warehouseName,
                        BigDecimal availableKg, long purchaseId) {}
