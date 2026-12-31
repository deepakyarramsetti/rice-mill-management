package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ChargeReceiptRequest(
    @Positive long agreementId,
    @NotNull LocalDate receiptDate,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal amount,
    @NotBlank String paymentMode,
    @Size(max = 80) String referenceNumber
) {}
