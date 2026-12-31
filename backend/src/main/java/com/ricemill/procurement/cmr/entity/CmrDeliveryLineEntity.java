package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_delivery_lines")
public class CmrDeliveryLineEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "delivery_id", nullable = false)
    private Long deliveryId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "warehouse_id", nullable = false)
    private Long warehouseId;

    @Column(name = "quantity_kg", nullable = false)
    private BigDecimal quantityKg;

    protected CmrDeliveryLineEntity() {}

    public CmrDeliveryLineEntity(long deliveryId, long productId, long warehouseId, BigDecimal quantityKg) {
        this.deliveryId = deliveryId;
        this.productId = productId;
        this.warehouseId = warehouseId;
        this.quantityKg = quantityKg;
    }
}
