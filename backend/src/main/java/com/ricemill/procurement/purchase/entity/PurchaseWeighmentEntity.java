package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "purchase_weighments")
public class PurchaseWeighmentEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "weighment_number", nullable = false)
    private String weighmentNumber;
    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;
    @Column(name = "weight_type", nullable = false)
    private String weightType;
    @Column(name = "weight_kg", nullable = false)
    private BigDecimal weightKg;
    @Column(name = "tare_warning", nullable = false)
    private boolean tareWarning;
    @Column(name = "weighed_at", nullable = false)
    private Instant weighedAt;
    @Column(name = "operator_user_id", nullable = false)
    private Long operatorUserId;
    private String remarks;

    protected PurchaseWeighmentEntity() {}

    public PurchaseWeighmentEntity(long millId, long purchaseId, String number, int sequence, String type,
                                   BigDecimal weight, boolean tareWarning, Instant weighedAt, long operatorId,
                                   String remarks) {
        this.millId = millId;
        this.purchaseId = purchaseId;
        this.weighmentNumber = number;
        this.sequenceNumber = sequence;
        this.weightType = type;
        this.weightKg = weight;
        this.tareWarning = tareWarning;
        this.weighedAt = weighedAt;
        this.operatorUserId = operatorId;
        this.remarks = remarks;
    }

    public Long getId() { return id; }
    public String getWeighmentNumber() { return weighmentNumber; }
    public Integer getSequenceNumber() { return sequenceNumber; }
    public String getWeightType() { return weightType; }
    public BigDecimal getWeightKg() { return weightKg; }
    public boolean isTareWarning() { return tareWarning; }
    public Instant getWeighedAt() { return weighedAt; }
    public Long getOperatorUserId() { return operatorUserId; }
    public String getRemarks() { return remarks; }
    public void setWeightKg(BigDecimal weightKg) { this.weightKg = weightKg; }
    public void setTareWarning(boolean tareWarning) { this.tareWarning = tareWarning; }
}
