package com.ricemill.operations.inventory.entity;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "paddy_stock_balances")
@IdClass(PaddyStockBalanceId.class)
public class PaddyStockBalanceEntity {
    @Id
    @Column(name = "mill_id")
    private long millId;

    @Id
    @Column(name = "warehouse_id")
    private long warehouseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", insertable = false, updatable = false)
    private MasterRecordEntity warehouse;

    @Id
    @Column(name = "variety_id")
    private long varietyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "variety_id", insertable = false, updatable = false)
    private MasterRecordEntity variety;

    @Id
    @Column(name = "lot_id")
    private long lotId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lot_id", insertable = false, updatable = false)
    private PaddyLotEntity lot;

    @Column(name = "quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityKg;

    public long getMillId() { return millId; }
    public long getWarehouseId() { return warehouseId; }
    public long getVarietyId() { return varietyId; }
    public long getLotId() { return lotId; }
    public BigDecimal getQuantityKg() { return quantityKg; }
    public PaddyLotEntity getLot() { return lot; }
}
