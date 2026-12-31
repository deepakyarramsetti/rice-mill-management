package com.ricemill.commercial.sales.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

public record CreateReturnRequest(
    @NotNull LocalDate returnDate,
    @NotBlank @Size(max = 500) String reason,
    @NotNull @Size(min = 1, max = 100) @Valid List<ReturnLineRequest> lines
) {}
