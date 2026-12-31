package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ChargeReceipt(
    long id, String receiptNumber, long agreementId, LocalDate receiptDate, BigDecimal amount,
    String paymentMode, String referenceNumber
) {}
