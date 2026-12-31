package com.ricemill.commercial.finance.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "production_batches")
public class FinanceBatchLookupEntity {
    @Id
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "batch_number", nullable = false)
    private String batchNumber;

    @Column(name = "production_date", nullable = false)
    private LocalDate productionDate;

    @Column(nullable = false)
    private String status;

    protected FinanceBatchLookupEntity() {
    }

    public Long getId() {
        return id;
    }

    public String getBatchNumber() {
        return batchNumber;
    }

    public LocalDate getProductionDate() {
        return productionDate;
    }

    public String getStatus() {
        return status;
    }
}
