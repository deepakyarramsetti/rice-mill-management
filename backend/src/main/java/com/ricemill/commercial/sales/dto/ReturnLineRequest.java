package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ReturnLineRequest(long invoiceLineId, @NotNull @Positive BigDecimal quantityKg) {}
