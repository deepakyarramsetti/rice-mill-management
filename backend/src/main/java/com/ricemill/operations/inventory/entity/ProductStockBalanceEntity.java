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
@Table(name = "product_stock_balances")
@IdClass(ProductBalanceKey.class)
public class ProductStockBalanceEntity {
    @Id @Column(name = "mill_id")
    private long millId;

    @Id @Column(name = "warehouse_id")
    private long warehouseId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warehouse_id", insertable = false, updatable = false)
    private MasterRecordEntity warehouse;

    @Id @Column(name = "product_id")
    private long productId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", insertable = false, updatable = false)
    private MasterRecordEntity product;

    @Column(name = "quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityKg;

    @Column(name = "average_cost_per_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal averageCostPerKg;

    protected ProductStockBalanceEntity() {}

    public ProductStockBalanceEntity(long millId, long warehouseId, long productId,
                                     BigDecimal quantityKg, BigDecimal averageCostPerKg) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.productId = productId;
        this.quantityKg = quantityKg;
        this.averageCostPerKg = averageCostPerKg;
    }

    public long getMillId() { return millId; }
    public long getWarehouseId() { return warehouseId; }
    public long getProductId() { return productId; }
    public BigDecimal getQuantityKg() { return quantityKg; }
    public BigDecimal getAverageCostPerKg() { return averageCostPerKg; }
    public void setQuantityKg(BigDecimal quantityKg) { this.quantityKg = quantityKg; }
    public void setAverageCostPerKg(BigDecimal averageCostPerKg) { this.averageCostPerKg = averageCostPerKg; }
}
