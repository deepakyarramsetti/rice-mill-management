package com.ricemill.operations.production.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "production_batch_expenses")
public class ProductionExpenseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false)
    private long batchId;

    @Column(name = "expense_category", nullable = false, length = 16)
    private String expenseCategory;

    @Column(nullable = false, length = 160)
    private String description;

    @Column(nullable = false, precision = 19, scale = 4)
    private BigDecimal amount;

    @Column(name = "operational_expense_id")
    private Long operationalExpenseId;

    protected ProductionExpenseEntity() {}

    public ProductionExpenseEntity(long batchId, String expenseCategory, String description, BigDecimal amount) {
        this.batchId = batchId;
        this.expenseCategory = expenseCategory;
        this.description = description;
        this.amount = amount;
    }
}
