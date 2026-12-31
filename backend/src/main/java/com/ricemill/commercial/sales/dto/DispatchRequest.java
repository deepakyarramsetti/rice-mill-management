package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record DispatchRequest(
    @NotNull LocalDate dispatchDate,
    @NotBlank @Size(max = 20) String vehicleNumber,
    @Size(max = 120) String driverName,
    @NotNull @Positive BigDecimal grossWeightKg,
    @NotNull @DecimalMin("0.0") BigDecimal tareWeightKg,
    @Size(max = 32) String ewayBillNumber,
    @Size(max = 1000) String remarks,
    @NotNull @Size(min = 1, max = 100) @Valid List<DispatchLineRequest> lines
) {}
