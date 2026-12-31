package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_agreement_entitlements")
@IdClass(CmrAgreementEntitlementId.class)
public class CmrAgreementEntitlementEntity {
    @Id
    @Column(name = "agreement_id")
    private Long agreementId;

    @Id
    @Column(name = "output_category")
    private String outputCategory;

    @Column(name = "client_percent", nullable = false)
    private BigDecimal clientPercent;

    protected CmrAgreementEntitlementEntity() {}

    public CmrAgreementEntitlementEntity(long agreementId, String outputCategory, BigDecimal clientPercent) {
        this.agreementId = agreementId;
        this.outputCategory = outputCategory;
        this.clientPercent = clientPercent;
    }
}
