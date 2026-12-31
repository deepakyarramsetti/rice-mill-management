package com.ricemill.operations.production.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "production_batches")
public class ProductionBatchEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "batch_number", nullable = false, length = 40)
    private String batchNumber;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(name = "paddy_lot_id")
    private Long paddyLotId;

    @Column(name = "cmr_paddy_lot_id")
    private Long cmrPaddyLotId;

    @Column(name = "cmr_agreement_id")
    private Long cmrAgreementId;

    @Column(name = "cmr_target_otr_percent", precision = 9, scale = 4)
    private BigDecimal cmrTargetOtrPercent;

    @Column(name = "cmr_actual_otr_percent", precision = 9, scale = 4)
    private BigDecimal cmrActualOtrPercent;

    @Column(name = "input_warehouse_id", nullable = false)
    private long inputWarehouseId;

    @Column(name = "output_warehouse_id", nullable = false)
    private long outputWarehouseId;

    @Column(name = "paddy_input_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal paddyInputKg;

    @Column(name = "production_line", length = 120)
    private String productionLine;

    @Column(name = "machine_id")
    private Long machineId;

    @Column(name = "operator_name", nullable = false, length = 120)
    private String operatorName;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "ended_at")
    private Instant endedAt;

    @Column(length = 1000)
    private String remarks;

    @Column(nullable = false, length = 16)
    private String status;

    @Column(name = "process_loss_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal processLossKg;

    @Column(name = "total_output_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalOutputKg;

    @Column(name = "mass_balance_difference_kg", precision = 19, scale = 4)
    private BigDecimal massBalanceDifferenceKg;

    @Column(name = "tolerance_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal toleranceKg;

    @Column(name = "rice_yield_percent", precision = 9, scale = 4)
    private BigDecimal riceYieldPercent;

    @Column(name = "byproduct_yield_percent", precision = 9, scale = 4)
    private BigDecimal byproductYieldPercent;

    @Column(name = "process_loss_percent", precision = 9, scale = 4)
    private BigDecimal processLossPercent;

    @Column(name = "cost_allocation_method", nullable = false, length = 8)
    private String costAllocationMethod;

    @Column(name = "paddy_cost_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal paddyCostAmount;

    @Column(name = "expense_cost_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal expenseCostAmount;

    @Column(name = "total_cost_amount", nullable = false, precision = 19, scale = 4)
    private BigDecimal totalCostAmount;

    @Column(name = "tolerance_review_reason", length = 500)
    private String toleranceReviewReason;

    @Column(name = "created_by", nullable = false)
    private long createdBy;

    @Column(name = "reviewed_by")
    private Long reviewedBy;

    @Column(name = "created_at", insertable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    protected ProductionBatchEntity() {}

    public ProductionBatchEntity(long millId, String batchNumber, LocalDate productionDate, Long paddyLotId,
                                 Long cmrPaddyLotId, Long cmrAgreementId, BigDecimal cmrTargetOtrPercent,
                                 long inputWarehouseId, long outputWarehouseId, BigDecimal paddyInputKg,
                                 String productionLine, Long machineId, String operatorName, Instant startedAt,
                                 String remarks, BigDecimal toleranceKg, BigDecimal paddyCostAmount, long createdBy) {
        this.millId = millId;
        this.batchNumber = batchNumber;
        this.productionDate = productionDate;
        this.paddyLotId = paddyLotId;
        this.cmrPaddyLotId = cmrPaddyLotId;
        this.cmrAgreementId = cmrAgreementId;
        this.cmrTargetOtrPercent = cmrTargetOtrPercent;
        this.inputWarehouseId = inputWarehouseId;
        this.outputWarehouseId = outputWarehouseId;
        this.paddyInputKg = paddyInputKg;
        this.productionLine = productionLine;
        this.machineId = machineId;
        this.operatorName = operatorName;
        this.startedAt = startedAt;
        this.remarks = remarks;
        this.status = "IN_PROGRESS";
        this.processLossKg = BigDecimal.ZERO;
        this.totalOutputKg = BigDecimal.ZERO;
        this.toleranceKg = toleranceKg;
        this.costAllocationMethod = "WEIGHT";
        this.paddyCostAmount = paddyCostAmount;
        this.expenseCostAmount = BigDecimal.ZERO;
        this.totalCostAmount = BigDecimal.ZERO;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
}
