package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_charges")
public class PurchaseChargeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "charge_type_id", nullable = false)
    private Long chargeTypeId;
    @Column(name = "rate_basis", nullable = false)
    private String rateBasis;
    @Column(name = "borne_by", nullable = false)
    private String borneBy;
    @Column(nullable = false)
    private BigDecimal rate;
    @Column(nullable = false)
    private BigDecimal amount = BigDecimal.ZERO;
    @Column(name = "value_confirmed", nullable = false)
    private boolean valueConfirmed;
    @Column(name = "confirmation_reason")
    private String confirmationReason;

    protected PurchaseChargeEntity() {}

    public PurchaseChargeEntity(long purchaseId, long chargeTypeId, String rateBasis, String borneBy, BigDecimal rate) {
        this.purchaseId = purchaseId;
        this.chargeTypeId = chargeTypeId;
        this.rateBasis = rateBasis;
        this.borneBy = borneBy;
        this.rate = rate;
        this.valueConfirmed = false;
    }

    public Long getId() { return id; }
    public String getRateBasis() { return rateBasis; }
    public String getBorneBy() { return borneBy; }
    public BigDecimal getRate() { return rate; }
    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }
    public boolean isValueConfirmed() { return valueConfirmed; }
    public void setValueConfirmed(boolean valueConfirmed) { this.valueConfirmed = valueConfirmed; }
    public String getConfirmationReason() { return confirmationReason; }
    public void setConfirmationReason(String confirmationReason) { this.confirmationReason = confirmationReason; }
}
