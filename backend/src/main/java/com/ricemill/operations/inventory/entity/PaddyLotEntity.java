package com.ricemill.operations.inventory.entity;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.math.RoundingMode;

@Entity
@Table(name = "paddy_lots")
public class PaddyLotEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "lot_number", nullable = false, length = 40)
    private String lotNumber;

    @Column(name = "purchase_id", nullable = false)
    private long purchaseId;

    @Column(name = "purchase_item_id", nullable = false)
    private long purchaseItemId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_item_id", insertable = false, updatable = false)
    private PaddyPurchaseItemEntity purchaseItem;

    @Column(name = "supplier_id", nullable = false)
    private long supplierId;

    @Column(name = "variety_id", nullable = false)
    private long varietyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variety_id", insertable = false, updatable = false)
    private MasterRecordEntity variety;

    @Column(name = "warehouse_id", nullable = false)
    private long warehouseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", insertable = false, updatable = false)
    private MasterRecordEntity warehouse;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "received_quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal receivedQuantityKg;

    @Column(name = "available_quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal availableQuantityKg;

    @Column(name = "reserved_quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal reservedQuantityKg;

    @Column(name = "consumed_quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal consumedQuantityKg;

    @Column(name = "grade_id")
    private Long gradeId;

    @Column(name = "moisture_percent", precision = 9, scale = 4)
    private BigDecimal moisturePercent;

    @Column(nullable = false, length = 16)
    private String status;

    public Long getId() { return id; }
    public long getMillId() { return millId; }
    public String getLotNumber() { return lotNumber; }
    public long getPurchaseId() { return purchaseId; }
    public long getPurchaseItemId() { return purchaseItemId; }
    public long getVarietyId() { return varietyId; }
    public String getVarietyName() { return variety.getName(); }
    public long getWarehouseId() { return warehouseId; }
    public String getWarehouseName() { return warehouse.getName(); }
    public Instant getReceivedAt() { return receivedAt; }
    public BigDecimal getAvailableQuantityKg() { return availableQuantityKg; }
    public String getStatus() { return status; }
    public BigDecimal getUnitCostPerKg() {
        BigDecimal weight = purchaseItem.getFinalWeightKg();
        BigDecimal amount = purchaseItem.getBaseAmount();
        return weight == null || weight.signum() == 0 || amount == null
            ? BigDecimal.ZERO : amount.divide(weight, 4, RoundingMode.HALF_UP);
    }
}
