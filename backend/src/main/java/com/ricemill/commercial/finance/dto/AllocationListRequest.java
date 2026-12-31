package com.ricemill.commercial.finance.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;

public record AllocationListRequest(@NotNull @Size(min = 1, max = 100) @Valid List<AllocationRequest> allocations) {}
