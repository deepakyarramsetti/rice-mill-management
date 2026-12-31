package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cmr_milling_charges")
public class CmrMillingChargeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_id", nullable = false)
    private Long agreementId;

    @Column(name = "production_batch_id", nullable = false)
    private Long productionBatchId;

    @Column(name = "charge_date", nullable = false)
    private LocalDate chargeDate;

    @Column(name = "input_quantity_kg", nullable = false)
    private BigDecimal inputQuantityKg;

    @Column(name = "rate_per_quintal", nullable = false)
    private BigDecimal ratePerQuintal;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "settled_amount", nullable = false)
    private BigDecimal settledAmount;

    protected CmrMillingChargeEntity() {}

    public Long getId() { return id; }
    public Long getMillId() { return millId; }
    public Long getAgreementId() { return agreementId; }
    public LocalDate getChargeDate() { return chargeDate; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getSettledAmount() { return settledAmount; }
}
