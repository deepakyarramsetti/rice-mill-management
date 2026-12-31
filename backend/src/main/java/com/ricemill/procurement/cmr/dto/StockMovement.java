package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record StockMovement(
    long id, Instant occurredAt, String transactionType, long agreementId, String agreementNumber,
    String itemReference, String itemName, String warehouseName, BigDecimal quantityDeltaKg,
    String sourceReference
) {}
