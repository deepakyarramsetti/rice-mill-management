package com.ricemill.operations.production.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class CmrEntitlementId implements Serializable {
    @Column(name = "agreement_id")
    private long agreementId;

    @Column(name = "output_category", length = 16)
    private String outputCategory;

    protected CmrEntitlementId() {}

    public CmrEntitlementId(long agreementId, String outputCategory) {
        this.agreementId = agreementId;
        this.outputCategory = outputCategory;
    }

    public long getAgreementId() { return agreementId; }
    public String getOutputCategory() { return outputCategory; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CmrEntitlementId that)) return false;
        return agreementId == that.agreementId && Objects.equals(outputCategory, that.outputCategory);
    }

    @Override
    public int hashCode() {
        return Objects.hash(agreementId, outputCategory);
    }
}
