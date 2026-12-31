package com.ricemill.operations.production.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_agreement_entitlements")
public class CmrEntitlementEntity {
    @EmbeddedId
    private CmrEntitlementId id;

    @Column(name = "client_percent", nullable = false, precision = 9, scale = 4)
    private BigDecimal clientPercent;

    protected CmrEntitlementEntity() {}
}
