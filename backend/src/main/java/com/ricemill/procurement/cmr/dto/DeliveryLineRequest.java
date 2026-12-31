package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record DeliveryLineRequest(
    @Positive long productId,
    @Positive long warehouseId,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal quantityKg
) {}
