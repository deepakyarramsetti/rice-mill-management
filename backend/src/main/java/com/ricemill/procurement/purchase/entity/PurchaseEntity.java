package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "purchases")
public class PurchaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private Long millId;

    @Column(name = "purchase_number", nullable = false)
    private String purchaseNumber;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(name = "broker_id")
    private Long brokerId;

    @Column(name = "vehicle_number", nullable = false)
    private String vehicleNumber;

    @Column(name = "driver_name")
    private String driverName;

    @Column(name = "driver_mobile")
    private String driverMobile;

    @Column(name = "expected_quantity_kg", nullable = false)
    private BigDecimal expectedQuantityKg;

    @Column(nullable = false)
    private String status;

    private String remarks;

    @Column(name = "rejection_reason")
    private String rejectionReason;

    @Column(name = "unload_warehouse_id")
    private Long unloadWarehouseId;

    @Column(name = "gross_weight_kg")
    private BigDecimal grossWeightKg;

    @Column(name = "tare_weight_kg")
    private BigDecimal tareWeightKg;

    @Column(name = "net_weight_kg")
    private BigDecimal netWeightKg;

    @Column(name = "weight_deduction_kg", nullable = false)
    private BigDecimal weightDeductionKg = BigDecimal.ZERO;

    @Column(name = "quality_rate_deduction", nullable = false)
    private BigDecimal qualityRateDeduction = BigDecimal.ZERO;

    @Column(name = "base_amount")
    private BigDecimal baseAmount;

    @Column(name = "charge_amount", nullable = false)
    private BigDecimal chargeAmount = BigDecimal.ZERO;

    @Column(name = "deduction_amount", nullable = false)
    private BigDecimal deductionAmount = BigDecimal.ZERO;

    @Column(name = "payable_amount")
    private BigDecimal payableAmount;

    @Column(name = "completed_at")
    private Instant completedAt;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected PurchaseEntity() {}

    public PurchaseEntity(long millId, String purchaseNumber, LocalDate purchaseDate, long supplierId, Long brokerId,
                          String vehicleNumber, String driverName, String driverMobile,
                          BigDecimal expectedQuantityKg, String remarks, long createdBy) {
        this.millId = millId;
        this.purchaseNumber = purchaseNumber;
        this.purchaseDate = purchaseDate;
        this.supplierId = supplierId;
        this.brokerId = brokerId;
        this.vehicleNumber = vehicleNumber;
        this.driverName = driverName;
        this.driverMobile = driverMobile;
        this.expectedQuantityKg = expectedQuantityKg;
        this.remarks = remarks;
        this.createdBy = createdBy;
        this.status = "DRAFT";
    }

    public Long getId() { return id; }
    public Long getMillId() { return millId; }
    public String getPurchaseNumber() { return purchaseNumber; }
    public LocalDate getPurchaseDate() { return purchaseDate; }
    public Long getSupplierId() { return supplierId; }
    public Long getBrokerId() { return brokerId; }
    public String getVehicleNumber() { return vehicleNumber; }
    public String getDriverName() { return driverName; }
    public String getDriverMobile() { return driverMobile; }
    public BigDecimal getExpectedQuantityKg() { return expectedQuantityKg; }
    public String getStatus() { return status; }
    public String getRemarks() { return remarks; }
    public String getRejectionReason() { return rejectionReason; }
    public Long getUnloadWarehouseId() { return unloadWarehouseId; }
    public BigDecimal getGrossWeightKg() { return grossWeightKg; }
    public BigDecimal getTareWeightKg() { return tareWeightKg; }
    public BigDecimal getNetWeightKg() { return netWeightKg; }
    public BigDecimal getWeightDeductionKg() { return weightDeductionKg; }
    public BigDecimal getQualityRateDeduction() { return qualityRateDeduction; }
    public BigDecimal getBaseAmount() { return baseAmount; }
    public BigDecimal getChargeAmount() { return chargeAmount; }
    public BigDecimal getDeductionAmount() { return deductionAmount; }
    public BigDecimal getPayableAmount() { return payableAmount; }

    public void updateDraft(LocalDate date, long supplierId, Long brokerId, String vehicleNumber,
                            String driverName, String driverMobile, BigDecimal expectedQuantityKg, String remarks) {
        this.purchaseDate = date;
        this.supplierId = supplierId;
        this.brokerId = brokerId;
        this.vehicleNumber = vehicleNumber;
        this.driverName = driverName;
        this.driverMobile = driverMobile;
        this.expectedQuantityKg = expectedQuantityKg;
        this.remarks = remarks;
    }

    public void setWeights(BigDecimal gross, BigDecimal tare, BigDecimal net) {
        this.grossWeightKg = gross;
        this.tareWeightKg = tare;
        this.netWeightKg = net;
    }

    public void setRejectionReason(String reason) { this.rejectionReason = reason; }
    public void setUnloadWarehouseId(Long warehouseId) { this.unloadWarehouseId = warehouseId; }
    public void setStatus(String status) { this.status = status; }
    public void setCompletionAmounts(BigDecimal weightDeductionKg, BigDecimal qualityRateDeduction,
                                     BigDecimal baseAmount, BigDecimal chargeAmount,
                                     BigDecimal deductionAmount, BigDecimal payableAmount, Instant completedAt) {
        this.weightDeductionKg = weightDeductionKg;
        this.qualityRateDeduction = qualityRateDeduction;
        this.baseAmount = baseAmount;
        this.chargeAmount = chargeAmount;
        this.deductionAmount = deductionAmount;
        this.payableAmount = payableAmount;
        this.status = "COMPLETED";
        this.completedAt = completedAt;
    }
}
