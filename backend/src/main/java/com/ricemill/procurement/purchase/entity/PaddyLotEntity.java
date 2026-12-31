package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity(name = "PurchasePaddyLotEntity")
@Table(name = "paddy_lots")
public class PaddyLotEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "lot_number", nullable = false)
    private String lotNumber;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "purchase_item_id", nullable = false)
    private Long purchaseItemId;
    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;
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
    @Column(name = "reserved_quantity_kg", nullable = false)
    private BigDecimal reservedQuantityKg = BigDecimal.ZERO;
    @Column(name = "consumed_quantity_kg", nullable = false)
    private BigDecimal consumedQuantityKg = BigDecimal.ZERO;
    @Column(name = "grade_id")
    private Long gradeId;
    @Column(name = "moisture_percent")
    private BigDecimal moisturePercent;
    @Column(nullable = false)
    private String status = "AVAILABLE";

    protected PaddyLotEntity() {}

    public PaddyLotEntity(long millId, String lotNumber, long purchaseId, long purchaseItemId, long supplierId,
                          long varietyId, long warehouseId, BigDecimal quantityKg, Long gradeId,
                          BigDecimal moisturePercent) {
        this.millId = millId;
        this.lotNumber = lotNumber;
        this.purchaseId = purchaseId;
        this.purchaseItemId = purchaseItemId;
        this.supplierId = supplierId;
        this.varietyId = varietyId;
        this.warehouseId = warehouseId;
        this.receivedAt = Instant.now();
        this.receivedQuantityKg = quantityKg;
        this.availableQuantityKg = quantityKg;
        this.gradeId = gradeId;
        this.moisturePercent = moisturePercent;
    }

    public Long getId() { return id; }
    public Long getMillId() { return millId; }
    public String getLotNumber() { return lotNumber; }
    public Long getPurchaseId() { return purchaseId; }
    public Long getPurchaseItemId() { return purchaseItemId; }
    public Long getSupplierId() { return supplierId; }
    public Long getVarietyId() { return varietyId; }
    public Long getWarehouseId() { return warehouseId; }
    public BigDecimal getAvailableQuantityKg() { return availableQuantityKg; }
    public String getStatus() { return status; }
}
