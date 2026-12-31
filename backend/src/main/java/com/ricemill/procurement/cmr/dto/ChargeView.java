package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ChargeView(
    long id, long agreementId, String agreementNumber, String ownerName, long productionBatchId,
    String batchNumber, LocalDate chargeDate, BigDecimal inputQuantityKg, BigDecimal ratePerQuintal,
    BigDecimal amount, BigDecimal settledAmount, BigDecimal outstandingAmount
) {}
