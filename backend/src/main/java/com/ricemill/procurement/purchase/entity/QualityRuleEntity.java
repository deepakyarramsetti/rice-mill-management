package com.ricemill.procurement.purchase.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "quality_deduction_rules")
public class QualityRuleEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "mill_id", nullable = false)
    private Long millId;
    @Column(nullable = false)
    private String code;
    @Column(nullable = false)
    private String name;
    @Column(nullable = false)
    private String metric;
    @Column(name = "minimum_value", nullable = false)
    private BigDecimal minimumValue;
    @Column(name = "maximum_value", nullable = false)
    private BigDecimal maximumValue;
    @Column(name = "effect_type", nullable = false)
    private String effectType;
    @Column(name = "effect_value", nullable = false)
    private BigDecimal effectValue;
    @Column(nullable = false)
    private boolean active = true;
    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    protected QualityRuleEntity() {}

    public QualityRuleEntity(long millId, String code, String name, String metric, BigDecimal minimumValue,
                             BigDecimal maximumValue, String effectType, BigDecimal effectValue, long createdBy) {
        this.millId = millId;
        this.code = code;
        this.name = name;
        this.metric = metric;
        this.minimumValue = minimumValue;
        this.maximumValue = maximumValue;
        this.effectType = effectType;
        this.effectValue = effectValue;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getMetric() { return metric; }
    public BigDecimal getMinimumValue() { return minimumValue; }
    public BigDecimal getMaximumValue() { return maximumValue; }
    public String getEffectType() { return effectType; }
    public BigDecimal getEffectValue() { return effectValue; }
    public boolean isActive() { return active; }
    public void deactivate() { this.active = false; }
}
