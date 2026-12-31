package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record DispatchLineRequest(@Positive long salesOrderLineId, @NotNull @Positive BigDecimal quantityKg) {}
