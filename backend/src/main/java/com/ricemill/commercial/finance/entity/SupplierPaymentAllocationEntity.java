package com.ricemill.commercial.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "supplier_payment_allocations")
public class SupplierPaymentAllocationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payment_id", nullable = false)
    private long paymentId;

    @Column(name = "purchase_id", nullable = false)
    private long purchaseId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    protected SupplierPaymentAllocationEntity() {
    }
}
