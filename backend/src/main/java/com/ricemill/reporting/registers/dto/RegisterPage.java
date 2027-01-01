package com.ricemill.reporting.registers.dto;

import java.util.List;

public record RegisterPage(
    RegisterType type,
    List<RegisterRow> items,
    int page,
    int size,
    long totalElements,
    int totalPages,
    RegisterTotals totals
) {}
