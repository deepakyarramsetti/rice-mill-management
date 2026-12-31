package com.ricemill.operations.production.entity;

import java.math.BigDecimal;

public record CmrLotStock(long id, long agreementId, long warehouseId, long varietyId,
                           BigDecimal availableKg, BigDecimal targetOtrPercent) {}
