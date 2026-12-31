package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_agreements")
public class CmrAgreementEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_number", nullable = false)
    private String agreementNumber;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "owner_code", nullable = false)
    private String ownerCode;

    @Column(name = "owner_contact")
    private String ownerContact;

    @Column(name = "target_otr_percent", nullable = false)
    private BigDecimal targetOtrPercent;

    @Column(name = "milling_charge_per_quintal", nullable = false)
    private BigDecimal millingChargePerQuintal;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected CmrAgreementEntity() {}

    public CmrAgreementEntity(long millId, String agreementNumber, String ownerName, String ownerCode,
                              String ownerContact, BigDecimal targetOtrPercent,
                              BigDecimal millingChargePerQuintal, long createdBy) {
        this.millId = millId;
        this.agreementNumber = agreementNumber;
        this.ownerName = ownerName;
        this.ownerCode = ownerCode;
        this.ownerContact = ownerContact;
        this.targetOtrPercent = targetOtrPercent;
        this.millingChargePerQuintal = millingChargePerQuintal;
        this.createdBy = createdBy;
        this.active = true;
    }

    public Long getId() { return id; }
    public Long getMillId() { return millId; }
    public String getAgreementNumber() { return agreementNumber; }
    public String getOwnerName() { return ownerName; }
    public String getOwnerCode() { return ownerCode; }
    public String getOwnerContact() { return ownerContact; }
    public BigDecimal getTargetOtrPercent() { return targetOtrPercent; }
    public BigDecimal getMillingChargePerQuintal() { return millingChargePerQuintal; }
    public boolean isActive() { return active; }
}
