package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;

public record DeliveryRequest(
    @Positive long agreementId,
    @NotNull LocalDate deliveryDate,
    @NotBlank @Size(max = 120) String receiptReference,
    @Size(max = 500) String remarks,
    @NotEmpty @Size(max = 100) @Valid List<DeliveryLineRequest> lines
) {}
