package com.ricemill.operations.production.dto;

import java.math.BigDecimal;

public record Expense(long id, String category, String description, BigDecimal amount) {}
