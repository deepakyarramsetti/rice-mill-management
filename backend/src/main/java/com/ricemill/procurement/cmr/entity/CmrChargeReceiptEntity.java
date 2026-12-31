package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "cmr_charge_receipts")
public class CmrChargeReceiptEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_id", nullable = false)
    private Long agreementId;

    @Column(name = "receipt_number", nullable = false)
    private String receiptNumber;

    @Column(name = "receipt_date", nullable = false)
    private LocalDate receiptDate;

    @Column(nullable = false)
    private BigDecimal amount;

    @Column(name = "payment_mode", nullable = false)
    private String paymentMode;

    @Column(name = "reference_number")
    private String referenceNumber;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected CmrChargeReceiptEntity() {}

    public CmrChargeReceiptEntity(long millId, long agreementId, String receiptNumber, LocalDate receiptDate,
                                  BigDecimal amount, String paymentMode, String referenceNumber, long createdBy) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.receiptNumber = receiptNumber;
        this.receiptDate = receiptDate;
        this.amount = amount;
        this.paymentMode = paymentMode;
        this.referenceNumber = referenceNumber;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
}
