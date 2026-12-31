package com.ricemill.procurement.purchase.entity;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "quality_inspections")
public class QualityInspectionEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(name = "purchase_id", nullable = false)
    private Long purchaseId;
    @Column(name = "moisture_percent", nullable = false)
    private BigDecimal moisturePercent;
    @Column(name = "foreign_material_percent", nullable = false)
    private BigDecimal foreignMaterialPercent;
    @Column(name = "damaged_grain_percent", nullable = false)
    private BigDecimal damagedGrainPercent;
    @Column(name = "grade_id")
    private Long gradeId;
    @Column(nullable = false)
    private String decision;
    @Column(name = "rejection_reason")
    private String rejectionReason;
    @Column(name = "rate_deduction_per_kg", nullable = false)
    private BigDecimal rateDeductionPerKg;
    @Column(name = "weight_deduction_percent", nullable = false)
    private BigDecimal weightDeductionPercent;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "matched_rules", nullable = false, columnDefinition = "json")
    private JsonNode matchedRules;
    private String remarks;
    @Column(name = "inspected_by", nullable = false)
    private Long inspectedBy;
    @Column(name = "inspected_at", nullable = false)
    private Instant inspectedAt;

    protected QualityInspectionEntity() {}

    public QualityInspectionEntity(long millId, long purchaseId, BigDecimal moisturePercent,
                                   BigDecimal foreignMaterialPercent, BigDecimal damagedGrainPercent,
                                   Long gradeId, String decision, String rejectionReason,
                                   BigDecimal rateDeductionPerKg, BigDecimal weightDeductionPercent,
                                   JsonNode matchedRules, String remarks, long inspectedBy) {
        this.millId = millId;
        this.purchaseId = purchaseId;
        this.moisturePercent = moisturePercent;
        this.foreignMaterialPercent = foreignMaterialPercent;
        this.damagedGrainPercent = damagedGrainPercent;
        this.gradeId = gradeId;
        this.decision = decision;
        this.rejectionReason = rejectionReason;
        this.rateDeductionPerKg = rateDeductionPerKg;
        this.weightDeductionPercent = weightDeductionPercent;
        this.matchedRules = matchedRules;
        this.remarks = remarks;
        this.inspectedBy = inspectedBy;
        this.inspectedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Long getGradeId() { return gradeId; }
    public String getDecision() { return decision; }
    public String getRejectionReason() { return rejectionReason; }
    public BigDecimal getMoisturePercent() { return moisturePercent; }
    public BigDecimal getForeignMaterialPercent() { return foreignMaterialPercent; }
    public BigDecimal getDamagedGrainPercent() { return damagedGrainPercent; }
    public BigDecimal getRateDeductionPerKg() { return rateDeductionPerKg; }
    public BigDecimal getWeightDeductionPercent() { return weightDeductionPercent; }
    public JsonNode getMatchedRules() { return matchedRules; }
    public String getRemarks() { return remarks; }
    public Instant getInspectedAt() { return inspectedAt; }
    public void accept() { this.decision = "ACCEPT"; }
    public void reject(String reason) { this.decision = "REJECT"; this.rejectionReason = reason; }
}
