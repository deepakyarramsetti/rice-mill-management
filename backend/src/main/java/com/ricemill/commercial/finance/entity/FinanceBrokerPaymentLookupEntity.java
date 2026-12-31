package com.ricemill.commercial.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "broker_payments")
public class FinanceBrokerPaymentLookupEntity {
    @Id
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    protected FinanceBrokerPaymentLookupEntity() {
    }
}
