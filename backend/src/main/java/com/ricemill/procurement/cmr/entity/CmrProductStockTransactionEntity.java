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
@Table(name = "cmr_product_stock_transactions")
public class CmrProductStockTransactionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_id", nullable = false)
    private Long agreementId;

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "production_batch_id")
    private Long productionBatchId;

    @Column(name = "delivery_id")
    private Long deliveryId;

    @Column(name = "transaction_type", nullable = false)
    private String transactionType;

    @Column(name = "quantity_delta_kg", nullable = false)
    private BigDecimal quantityDeltaKg;

    @Column(name = "actor_user_id", nullable = false)
    private Long actorUserId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected CmrProductStockTransactionEntity() {}

    public CmrProductStockTransactionEntity(long millId, long agreementId, long warehouseId, long productId,
                                            Long productionBatchId, Long deliveryId, String transactionType,
                                            BigDecimal quantityDeltaKg, long actorUserId) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.warehouseId = warehouseId;
        this.productId = productId;
        this.productionBatchId = productionBatchId;
        this.deliveryId = deliveryId;
        this.transactionType = transactionType;
        this.quantityDeltaKg = quantityDeltaKg;
        this.actorUserId = actorUserId;
        this.occurredAt = Instant.now();
    }
}
