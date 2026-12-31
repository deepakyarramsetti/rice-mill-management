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
@Table(name = "paddy_stock_transactions")
public class PaddyStockTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "lot_id", nullable = false)
    private Long lotId;
    @Column(name = "variety_id", nullable = false)
    private Long varietyId;
    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;
    @Column(name = "transaction_type", nullable = false)
    private String transactionType;
    @Column(name = "quantity_delta_kg", nullable = false)
    private BigDecimal quantityDeltaKg;
    @Column(name = "source_type", nullable = false)
    private String sourceType;
    @Column(name = "source_id", nullable = false)
    private Long sourceId;
    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;
    private String reason;
    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected PaddyStockTransactionEntity() {}

    public PaddyStockTransactionEntity(long millId, long lotId, long varietyId, long warehouseId,
                                       String transactionType, BigDecimal quantityDeltaKg, String sourceType,
                                       long sourceId, long actorUserId, String reason) {
        this.millId = millId;
        this.lotId = lotId;
        this.varietyId = varietyId;
        this.warehouseId = warehouseId;
        this.transactionType = transactionType;
        this.quantityDeltaKg = quantityDeltaKg;
        this.sourceType = sourceType;
        this.sourceId = sourceId;
        this.actorUserId = actorUserId;
        this.reason = reason;
        this.occurredAt = Instant.now();
    }
}
