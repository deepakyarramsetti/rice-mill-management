package com.ricemill.operations.production.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;

public record ExpenseListRequest(@NotNull @Size(max = 100) @Valid List<com.ricemill.operations.production.dto.ExpenseRequest> expenses) {}
