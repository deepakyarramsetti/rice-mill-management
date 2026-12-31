package com.ricemill.common.persistence.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public final class MillSettingsDtos {
    private MillSettingsDtos() {}

    public record MillSettingsRequest(
        @NotBlank @Size(max = 160) String name,
        @Size(max = 500) String address,
        @Size(max = 15) String gstin,
        @Pattern(regexp = "(0[1-9]|[12][0-9]|3[0-8])") String stateCode,
        @Size(max = 30) String phone,
        @Size(max = 160) String bankName,
        @Size(max = 80) String bankAccountNumber,
        @Size(max = 11) String bankIfsc
    ) {}

    public record MillSettingsResponse(
        long id,
        String name,
        String address,
        String gstin,
        String stateCode,
        String phone,
        String bankName,
        String bankAccountNumber,
        String bankIfsc,
        String logoDataUrl
    ) {}

    public record MillPrintDetails(
        String name,
        String address,
        String gstin,
        String stateCode,
        String phone,
        String bankName,
        String bankAccountNumber,
        String bankIfsc,
        String logoDataUrl
    ) {}
}
