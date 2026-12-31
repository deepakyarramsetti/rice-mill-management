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
@Table(name = "opening_balance_entries")
public class OpeningBalanceEntryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "balance_type", nullable = false, length = 16)
    private String balanceType;

    @Column(name = "master_record_id", nullable = false)
    private long masterRecordId;

    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Column(precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(length = 2)
    private String direction;

    @Column(name = "quantity_kg", precision = 19, scale = 4)
    private BigDecimal quantityKg;

    @Column(name = "bag_count")
    private Long bagCount;

    private Long pieces;

    @Column(name = "import_batch_id", nullable = false)
    private long importBatchId;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Column(name = "created_at", nullable = false)
    @CreationTimestamp(source = SourceType.DB)
    private Instant createdAt;

    @Column(name = "warehouse_key", insertable = false, updatable = false)
    private Long warehouseKey;

    protected OpeningBalanceEntryEntity() {}

    public OpeningBalanceEntryEntity(long millId, String balanceType, long masterRecordId, Long warehouseId,
                                     BigDecimal amount, String direction, BigDecimal quantityKg, Long bagCount,
                                     Long pieces, long importBatchId, long createdBy) {
        this.millId = millId;
        this.balanceType = balanceType;
        this.masterRecordId = masterRecordId;
        this.warehouseId = warehouseId;
        this.amount = amount;
        this.direction = direction;
        this.quantityKg = quantityKg;
        this.bagCount = bagCount;
        this.pieces = pieces;
        this.importBatchId = importBatchId;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
}
