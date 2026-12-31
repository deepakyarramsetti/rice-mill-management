package com.ricemill.procurement.cmr.entity;

import java.io.Serializable;
import java.util.Objects;

public class CmrAgreementEntitlementId implements Serializable {
    private Long agreementId;
    private String outputCategory;

    public CmrAgreementEntitlementId() {}

    public CmrAgreementEntitlementId(Long agreementId, String outputCategory) {
        this.agreementId = agreementId;
        this.outputCategory = outputCategory;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CmrAgreementEntitlementId that)) return false;
        return Objects.equals(agreementId, that.agreementId)
            && Objects.equals(outputCategory, that.outputCategory);
    }

    @Override
    public int hashCode() {
        return Objects.hash(agreementId, outputCategory);
    }
}
