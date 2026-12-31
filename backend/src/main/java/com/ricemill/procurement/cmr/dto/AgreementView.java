package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;
import java.util.List;

public record AgreementView(
    long id, String agreementNumber, String ownerName, String ownerCode, String ownerContact,
    BigDecimal targetOtrPercent, BigDecimal millingChargePerQuintal, boolean active,
    BigDecimal paddyAvailableKg, BigDecimal productAvailableKg, BigDecimal chargesOutstanding,
    List<Entitlement> entitlements
) {}
