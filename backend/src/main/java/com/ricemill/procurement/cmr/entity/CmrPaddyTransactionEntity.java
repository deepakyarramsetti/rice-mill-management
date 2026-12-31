package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "cmr_paddy_transactions")
public class CmrPaddyTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "lot_id", nullable = false)
    private Long lotId;

    @Column(name = "transaction_type", nullable = false)
    private String transactionType;

    @Column(name = "quantity_delta_kg", nullable = false)
    private BigDecimal quantityDeltaKg;

    @Column(name = "source_id")
    private Long sourceId;

    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;

    private String reason;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected CmrPaddyTransactionEntity() {}

    public CmrPaddyTransactionEntity(long millId, long lotId, String transactionType, BigDecimal quantityDeltaKg,
                                     Long sourceId, long actorUserId, String reason, Instant occurredAt) {
        this.millId = millId;
        this.lotId = lotId;
        this.transactionType = transactionType;
        this.quantityDeltaKg = quantityDeltaKg;
        this.sourceId = sourceId;
        this.actorUserId = actorUserId;
        this.reason = reason;
        this.occurredAt = occurredAt;
    }
}
