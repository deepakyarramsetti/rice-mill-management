package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_items")
public class PurchaseItemEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "line_number", nullable = false)
    private Integer lineNumber;
    @Column(name = "variety_id", nullable = false)
    private Long varietyId;
    @Column(name = "expected_quantity_kg", nullable = false)
    private BigDecimal expectedQuantityKg;
    @Column(nullable = false)
    private BigDecimal rate;
    @Column(name = "rate_unit", nullable = false)
    private String rateUnit;
    @Column(name = "bag_weight_kg")
    private BigDecimal bagWeightKg;
    @Column(name = "bag_count")
    private Long bagCount;
    @Column(name = "final_weight_kg")
    private BigDecimal finalWeightKg;
    @Column(name = "payable_weight_kg")
    private BigDecimal payableWeightKg;
    @Column(name = "rate_deduction", nullable = false)
    private BigDecimal rateDeduction = BigDecimal.ZERO;
    @Column(name = "base_amount")
    private BigDecimal baseAmount;
    @Column(name = "deduction_amount", nullable = false)
    private BigDecimal deductionAmount = BigDecimal.ZERO;
    @Column(name = "rate_confirmed", nullable = false)
    private boolean rateConfirmed;

    protected PurchaseItemEntity() {}

    public PurchaseItemEntity(long purchaseId, int lineNumber, long varietyId, BigDecimal expectedQuantityKg,
                              BigDecimal rate, String rateUnit, BigDecimal bagWeightKg, Long bagCount) {
        this.purchaseId = purchaseId;
        this.lineNumber = lineNumber;
        this.varietyId = varietyId;
        this.expectedQuantityKg = expectedQuantityKg;
        this.rate = rate;
        this.rateUnit = rateUnit;
        this.bagWeightKg = bagWeightKg;
        this.bagCount = bagCount;
        this.rateConfirmed = false;
    }

    public Long getId() { return id; }
    public Long getPurchaseId() { return purchaseId; }
    public Integer getLineNumber() { return lineNumber; }
    public Long getVarietyId() { return varietyId; }
    public BigDecimal getExpectedQuantityKg() { return expectedQuantityKg; }
    public BigDecimal getRate() { return rate; }
    public String getRateUnit() { return rateUnit; }
    public BigDecimal getBagWeightKg() { return bagWeightKg; }
    public Long getBagCount() { return bagCount; }
    public BigDecimal getFinalWeightKg() { return finalWeightKg; }
    public BigDecimal getPayableWeightKg() { return payableWeightKg; }
    public BigDecimal getRateDeduction() { return rateDeduction; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getDeductionAmount() { return deductionAmount; }
    public boolean isRateConfirmed() { return rateConfirmed; }
    public void setRateConfirmed(boolean rateConfirmed) { this.rateConfirmed = rateConfirmed; }

    public void complete(BigDecimal finalWeight, BigDecimal payableWeight, BigDecimal rateDeduction,
                         BigDecimal baseAmount, BigDecimal deductionAmount) {
        this.finalWeightKg = finalWeight;
        this.payableWeightKg = payableWeight;
        this.rateDeduction = rateDeduction;
        this.baseAmount = baseAmount;
        this.deductionAmount = deductionAmount;
    }
}
