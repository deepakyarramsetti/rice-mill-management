package com.ricemill.administration.masters.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.SourceType;

@Entity
@Table(name = "packaging_stock_transactions")
public class PackagingStockTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "warehouse_id", nullable = false)
    private long warehouseId;

    @Column(name = "packaging_id", nullable = false)
    private long packagingId;

    @Column(name = "transaction_type", nullable = false, length = 32)
    private String transactionType;

    @Column(name = "quantity_delta_pieces", nullable = false)
    private long quantityDeltaPieces;

    @Column(name = "source_type", nullable = false, length = 32)
    private String sourceType;

    @Column(name = "source_id", nullable = false)
    private long sourceId;

    @Column(name = "actor_user_id", nullable = false)
    private long actorUserId;

    @Column(name = "occurred_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant occurredAt;

    protected PackagingStockTransactionEntity() {}

    public PackagingStockTransactionEntity(long millId, long warehouseId, long packagingId, long pieces,
                                           long entryId, long actorId) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.packagingId = packagingId;
        this.transactionType = "OPENING_BALANCE";
        this.quantityDeltaPieces = pieces;
        this.sourceType = "OPENING_BALANCE";
        this.sourceId = entryId;
        this.actorUserId = actorId;
    }
}
