package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity(name = "PurchasePaddyStockBalanceEntity")
@Table(name = "paddy_stock_balances")
@IdClass(PaddyStockBalanceId.class)
public class PaddyStockBalanceEntity {
    @Id @Column(name = "mill_id")
    private Long millId;
    @Id @Column(name = "warehouse_id")
    private Long warehouseId;
    @Id @Column(name = "variety_id")
    private Long varietyId;
    @Id @Column(name = "lot_id")
    private Long lotId;
    @Column(name = "quantity_kg", nullable = false)
    private BigDecimal quantityKg;

    protected PaddyStockBalanceEntity() {}

    public PaddyStockBalanceEntity(long millId, long warehouseId, long varietyId, long lotId, BigDecimal quantityKg) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.varietyId = varietyId;
        this.lotId = lotId;
        this.quantityKg = quantityKg;
    }
}
