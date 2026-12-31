package com.ricemill.commercial.finance.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CustomerReceiptRequest(
    @Positive long customerId, @NotNull LocalDate receiptDate, @NotNull @Positive BigDecimal amount,
    @NotBlank String paymentMode, @Size(max = 80) String referenceNumber,
    @Size(max = 1000) String remarks, @Size(max = 100) @Valid List<AllocationRequest> allocations
) {}
