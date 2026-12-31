package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record PaddyReceiptRequest(
    @Positive long agreementId,
    @NotBlank @Size(max = 40) String lotNumber,
    @Positive long varietyId,
    @Positive long warehouseId,
    @NotNull LocalDate receivedDate,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal quantityKg,
    @Size(max = 500) String remarks
) {}
