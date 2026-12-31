package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cmr_paddy_lots")
public class CmrPaddyLotEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_id", nullable = false)
    private Long agreementId;

    @Column(name = "lot_number", nullable = false)
    private String lotNumber;

    @Column(name = "variety_id", nullable = false)
    private Long varietyId;

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "received_quantity_kg", nullable = false)
    private BigDecimal receivedQuantityKg;

    @Column(name = "available_quantity_kg", nullable = false)
    private BigDecimal availableQuantityKg;

    @Column(name = "consumed_quantity_kg", nullable = false)
    private BigDecimal consumedQuantityKg;

    @Column(nullable = false)
    private String status;

    protected CmrPaddyLotEntity() {}

    public CmrPaddyLotEntity(long millId, long agreementId, String lotNumber, long varietyId,
                             long warehouseId, BigDecimal receivedQuantityKg, BigDecimal availableQuantityKg,
                             Instant receivedAt) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.lotNumber = lotNumber;
        this.varietyId = varietyId;
        this.warehouseId = warehouseId;
        this.receivedQuantityKg = receivedQuantityKg;
        this.availableQuantityKg = availableQuantityKg;
        this.consumedQuantityKg = BigDecimal.ZERO;
        this.receivedAt = receivedAt;
        this.status = "AVAILABLE";
    }

    public Long getId() { return id; }
    public Long getMillId() { return millId; }
    public Long getAgreementId() { return agreementId; }
    public String getLotNumber() { return lotNumber; }
    public Long getVarietyId() { return varietyId; }
    public Long getWarehouseId() { return warehouseId; }
    public Instant getReceivedAt() { return receivedAt; }
    public BigDecimal getReceivedQuantityKg() { return receivedQuantityKg; }
    public BigDecimal getAvailableQuantityKg() { return availableQuantityKg; }
    public BigDecimal getConsumedQuantityKg() { return consumedQuantityKg; }
    public String getStatus() { return status; }
}
