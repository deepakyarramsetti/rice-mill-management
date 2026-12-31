package com.ricemill.procurement.cmr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.util.List;

public record AgreementRequest(
    @NotBlank @Size(max = 40) String agreementNumber,
    @NotBlank @Size(max = 160) String ownerName,
    @NotBlank @Size(max = 64) String ownerCode,
    @Size(max = 120) String ownerContact,
    @NotNull @DecimalMin(value = "0", inclusive = false) BigDecimal targetOtrPercent,
    @NotNull @DecimalMin("0") BigDecimal millingChargePerQuintal,
    @NotEmpty @Size(min = 5, max = 5) @Valid List<EntitlementRequest> entitlements
) {}
