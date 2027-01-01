package com.ricemill.reporting.registers.dto;

import java.time.LocalDate;

public record RegisterFilters(
    LocalDate fromDate,
    LocalDate toDate,
    Long partyId,
    Long productId,
    Long warehouseId,
    int page,
    int size
) {}
