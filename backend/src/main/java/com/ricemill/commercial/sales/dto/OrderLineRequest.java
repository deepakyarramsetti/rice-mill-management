package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record OrderLineRequest(
    @Positive long productId,
    Long gradeId,
    @Positive long warehouseId,
    @NotNull @Positive BigDecimal quantityKg,
    @NotNull @DecimalMin("0.0") BigDecimal ratePerKg,
    @NotNull @DecimalMin("0.0") BigDecimal discountAmount
) {}
