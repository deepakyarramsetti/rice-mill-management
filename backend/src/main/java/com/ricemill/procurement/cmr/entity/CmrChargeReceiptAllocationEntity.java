package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_charge_receipt_allocations")
public class CmrChargeReceiptAllocationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "receipt_id", nullable = false)
    private Long receiptId;

    @Column(name = "charge_id", nullable = false)
    private Long chargeId;

    @Column(nullable = false)
    private BigDecimal amount;

    protected CmrChargeReceiptAllocationEntity() {}

    public CmrChargeReceiptAllocationEntity(long millId, long receiptId, long chargeId, BigDecimal amount) {
        this.millId = millId;
        this.receiptId = receiptId;
        this.chargeId = chargeId;
        this.amount = amount;
    }
}
