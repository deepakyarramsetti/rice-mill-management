package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;

public record PaddyLot(
    long id, long agreementId, String agreementNumber, String ownerName, String lotNumber,
    long varietyId, String varietyName, long warehouseId, String warehouseName,
    BigDecimal receivedKg, BigDecimal availableKg, BigDecimal consumedKg, String status
) {}
