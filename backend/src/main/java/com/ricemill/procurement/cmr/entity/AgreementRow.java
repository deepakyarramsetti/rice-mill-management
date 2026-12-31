package com.ricemill.procurement.cmr.entity;

import java.math.BigDecimal;

public record AgreementRow(
    long id, String agreementNumber, String ownerName, String ownerCode, String ownerContact,
    BigDecimal targetOtrPercent, BigDecimal millingChargePerQuintal, boolean active,
    BigDecimal paddyAvailableKg, BigDecimal productAvailableKg, BigDecimal chargesOutstanding
) {}
