package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "cmr_deliveries")
public class CmrDeliveryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "agreement_id", nullable = false)
    private Long agreementId;

    @Column(name = "delivery_number", nullable = false)
    private String deliveryNumber;

    @Column(name = "delivery_date", nullable = false)
    private LocalDate deliveryDate;

    @Column(name = "receipt_reference", nullable = false)
    private String receiptReference;

    private String remarks;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected CmrDeliveryEntity() {}

    public CmrDeliveryEntity(long millId, long agreementId, String deliveryNumber, LocalDate deliveryDate,
                             String receiptReference, String remarks, long createdBy) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.deliveryNumber = deliveryNumber;
        this.deliveryDate = deliveryDate;
        this.receiptReference = receiptReference;
        this.remarks = remarks;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
}
