package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record InvoiceDraftLineRequest(
    @Positive long invoiceLineId,
    @NotNull @DecimalMin("0.0") BigDecimal ratePerKg,
    @NotNull @DecimalMin("0.0") BigDecimal discountAmount
) {}
