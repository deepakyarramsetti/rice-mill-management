package com.ricemill.commercial.sales.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record UpdateInvoiceDraftRequest(
    @Size(max = 1000) String remarks,
    @NotNull @Size(min = 1, max = 100) @Valid List<InvoiceDraftLineRequest> lines
) {}
