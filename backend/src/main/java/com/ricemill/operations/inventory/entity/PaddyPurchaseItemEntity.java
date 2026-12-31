package com.ricemill.operations.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "purchase_items")
public class PaddyPurchaseItemEntity {
    @Id
    private Long id;

    @Column(name = "final_weight_kg", precision = 19, scale = 4)
    private BigDecimal finalWeightKg;

    @Column(name = "base_amount", precision = 19, scale = 4)
    private BigDecimal baseAmount;

    protected PaddyPurchaseItemEntity() {}

    public BigDecimal getFinalWeightKg() { return finalWeightKg; }
    public BigDecimal getBaseAmount() { return baseAmount; }
}
