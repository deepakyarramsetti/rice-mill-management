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

@Entity
@Table(name = "packaging_stock_balances")
@IdClass(PackagingBalanceKey.class)
public class PackagingStockBalanceEntity {
    @Id @Column(name = "mill_id")
    private long millId;

    @Id @Column(name = "warehouse_id")
    private long warehouseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", insertable = false, updatable = false)
    private MasterRecordEntity warehouse;

    @Id @Column(name = "packaging_id")
    private long packagingId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "packaging_id", insertable = false, updatable = false)
    private MasterRecordEntity packaging;

    @Column(nullable = false)
    private long pieces;

    protected PackagingStockBalanceEntity() {}

    public PackagingStockBalanceEntity(long millId, long warehouseId, long packagingId, long pieces) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.packagingId = packagingId;
        this.pieces = pieces;
    }

    public long getMillId() { return millId; }
    public long getWarehouseId() { return warehouseId; }
    public long getPackagingId() { return packagingId; }
    public long getPieces() { return pieces; }
    public void setPieces(long pieces) { this.pieces = pieces; }
}
