package com.ricemill.commercial.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "customer_receipt_allocations")
public class CustomerReceiptAllocationEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "receipt_id", nullable = false)
    private long receiptId;

    @Column(name = "invoice_id", nullable = false)
    private long invoiceId;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    protected CustomerReceiptAllocationEntity() {
    }
}
