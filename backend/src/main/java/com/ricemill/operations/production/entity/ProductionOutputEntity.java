package com.ricemill.operations.production.entity;

import com.ricemill.administration.masters.entity.MasterRecordEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "production_outputs")
public class ProductionOutputEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "batch_id", nullable = false)
    private long batchId;

    @Column(name = "output_category", nullable = false, length = 16)
    private String outputCategory;

    @Column(name = "product_id", nullable = false)
    private long productId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", insertable = false, updatable = false)
    private MasterRecordEntity product;

    @Column(name = "quantity_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal quantityKg;

    @Column(name = "grade_id")
    private Long gradeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "grade_id", insertable = false, updatable = false)
    private MasterRecordEntity grade;

    @Column(name = "bag_count", nullable = false)
    private long bagCount;

    @Column(name = "bag_type_id")
    private Long bagTypeId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bag_type_id", insertable = false, updatable = false)
    private MasterRecordEntity bagType;

    @Column(name = "packaging_pieces", nullable = false)
    private long packagingPieces;

    @Column(name = "nrv_per_kg", precision = 19, scale = 4)
    private BigDecimal nrvPerKg;

    @Column(name = "allocated_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal allocatedCost = BigDecimal.ZERO;

    @Column(name = "unit_cost", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCost = BigDecimal.ZERO;

    protected ProductionOutputEntity() {}

    public ProductionOutputEntity(long batchId, String outputCategory, long productId, BigDecimal quantityKg,
                                  Long gradeId, long bagCount, Long bagTypeId, long packagingPieces,
                                  BigDecimal nrvPerKg) {
        this.batchId = batchId;
        this.outputCategory = outputCategory;
        this.productId = productId;
        this.quantityKg = quantityKg;
        this.gradeId = gradeId;
        this.bagCount = bagCount;
        this.bagTypeId = bagTypeId;
        this.packagingPieces = packagingPieces;
        this.nrvPerKg = nrvPerKg;
    }

    public Long getId() { return id; }
}
