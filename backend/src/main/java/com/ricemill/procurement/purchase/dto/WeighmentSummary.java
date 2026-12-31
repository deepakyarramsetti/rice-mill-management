package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record WeighmentSummary(long id, String weighmentNumber, int sequenceNumber, String weightType,
                               BigDecimal weightKg, Instant weighedAt, long operatorUserId, String operatorName,
                               String remarks, boolean tareWarning) {}
