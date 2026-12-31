package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaddyStockTransaction(long id, String transactionType, BigDecimal quantityDeltaKg,
                                    String sourceType, long sourceId, String reason, Instant occurredAt,
                                    String lotNumber, String varietyCode, String varietyName,
                                    String warehouseCode, String warehouseName) {}
