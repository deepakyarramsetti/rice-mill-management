package com.ricemill.operations.production.dto;

import java.math.BigDecimal;

public record ExpenseRequest(String category, String description, BigDecimal amount) {}
