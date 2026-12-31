package com.ricemill.administration.masters.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;

@Entity
@Table(name = "product_stock_transactions")
public class ProductStockTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "warehouse_id", nullable = false)
    private long warehouseId;

    @Column(name = "product_id", nullable = false)
    private long productId;

    @Column(name = "batch_id")
    private Long batchId;

    @Column(name = "opening_balance_entry_id")
    private Long openingBalanceEntryId;

    @Column(name = "inventory_movement_id")
    private Long inventoryMovementId;

    @Column(name = "dispatch_line_id")
    private Long dispatchLineId;

    @Column(name = "sales_return_line_id")
    private Long salesReturnLineId;

    @Column(name = "transaction_type", nullable = false, length = 24)
    private String transactionType;

    @Column(name = "quantity_delta_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityDeltaKg;

    @Column(name = "unit_cost_per_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCostPerKg;

    @Column(name = "occurred_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant occurredAt;

    protected ProductStockTransactionEntity() {}

    public ProductStockTransactionEntity(long millId, long warehouseId, long productId, long entryId,
                                         BigDecimal quantityKg) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.productId = productId;
        this.openingBalanceEntryId = entryId;
        this.transactionType = "OPENING_BALANCE";
        this.quantityDeltaKg = quantityKg;
        this.unitCostPerKg = BigDecimal.ZERO;
    }
}
