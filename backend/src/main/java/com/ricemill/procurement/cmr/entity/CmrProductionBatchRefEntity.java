package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "production_batches")
public class CmrProductionBatchRefEntity {
    @Id
    private Long id;

    @Column(name = "batch_number")
    private String batchNumber;

    protected CmrProductionBatchRefEntity() {}
}
