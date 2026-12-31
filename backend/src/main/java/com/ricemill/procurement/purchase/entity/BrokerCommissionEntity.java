package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "broker_commissions")
public class BrokerCommissionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "broker_id", nullable = false)
    private Long brokerId;
    @Column(name = "commission_basis", nullable = false)
    private String commissionBasis;
    @Column(name = "commission_rate", nullable = false)
    private BigDecimal commissionRate;
    @Column(name = "calculation_base", nullable = false)
    private BigDecimal calculationBase;
    @Column(name = "commission_amount", nullable = false)
    private BigDecimal commissionAmount;
    @Column(nullable = false)
    private String status = "PAYABLE";

    protected BrokerCommissionEntity() {}

    public BrokerCommissionEntity(long millId, long purchaseId, long brokerId, String basis, BigDecimal rate,
                                  BigDecimal calculationBase, BigDecimal amount) {
        this.millId = millId;
        this.purchaseId = purchaseId;
        this.brokerId = brokerId;
        this.commissionBasis = basis;
        this.commissionRate = rate;
        this.calculationBase = calculationBase;
        this.commissionAmount = amount;
    }

    public Long getId() { return id; }
    public String getCommissionBasis() { return commissionBasis; }
    public BigDecimal getCommissionRate() { return commissionRate; }
    public BigDecimal getCalculationBase() { return calculationBase; }
    public BigDecimal getCommissionAmount() { return commissionAmount; }
    public String getStatus() { return status; }
}
