package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

public record CreateOrderRequest(
    @Positive long customerId,
    @NotNull LocalDate orderDate,
    LocalDate deliveryDate,
    @Size(max = 500) String paymentTerms,
    @Size(max = 1000) String remarks,
    @NotNull @Size(min = 1, max = 100) @Valid List<OrderLineRequest> lines
) {}
