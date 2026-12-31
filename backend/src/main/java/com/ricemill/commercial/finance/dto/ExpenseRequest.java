package com.ricemill.commercial.finance.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
    @NotNull LocalDate expenseDate,
    @NotBlank String category,
    @NotNull @DecimalMin(value = "0.0001") BigDecimal amount,
    @NotBlank String paymentMode,
    @Size(max = 160) String vendor,
    @NotBlank @Size(max = 500) String description,
    @Size(max = 1000) String remarks,
    @Positive Long productionBatchId
) {}
