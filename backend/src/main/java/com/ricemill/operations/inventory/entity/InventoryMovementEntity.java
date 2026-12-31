package com.ricemill.operations.inventory.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "inventory_movements")
public class InventoryMovementEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "mill_id", nullable = false)
    private long millId;

    @Column(name = "movement_number", nullable = false, length = 40)
    private String movementNumber;

    @Column(name = "movement_type", nullable = false, length = 16)
    private String movementType;

    @Column(name = "inventory_type", nullable = false, length = 16)
    private String inventoryType;

    @Column(name = "item_id", nullable = false)
    private long itemId;

    @Column(name = "lot_id")
    private Long lotId;

    @Column(name = "source_warehouse_id", nullable = false)
    private long sourceWarehouseId;

    @Column(name = "destination_warehouse_id")
    private Long destinationWarehouseId;

    @Column(name = "quantity_kg", precision = 19, scale = 4)
    private BigDecimal quantityKg;

    @Column(name = "quantity_pieces")
    private Long quantityPieces;

    @Column(name = "counted_quantity_kg", precision = 19, scale = 4)
    private BigDecimal countedQuantityKg;

    @Column(name = "counted_pieces")
    private Long countedPieces;

    @Column(name = "unit_cost_per_kg", nullable = false, precision = 19, scale = 4)
    private BigDecimal unitCostPerKg;

    @Column(name = "effective_date", nullable = false)
    private LocalDate effectiveDate;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(name = "actor_user_id", nullable = false)
    private long actorUserId;

    protected InventoryMovementEntity() {}

    public InventoryMovementEntity(long millId, String movementNumber, String movementType, String inventoryType,
                                   long itemId, Long lotId, long sourceWarehouseId, Long destinationWarehouseId,
                                   BigDecimal quantityKg, Long quantityPieces, BigDecimal countedQuantityKg,
                                   Long countedPieces, BigDecimal unitCostPerKg, LocalDate effectiveDate,
                                   String reason, long actorUserId) {
        this.millId = millId;
        this.movementNumber = movementNumber;
        this.movementType = movementType;
        this.inventoryType = inventoryType;
        this.itemId = itemId;
        this.lotId = lotId;
        this.sourceWarehouseId = sourceWarehouseId;
        this.destinationWarehouseId = destinationWarehouseId;
        this.quantityKg = quantityKg;
        this.quantityPieces = quantityPieces;
        this.countedQuantityKg = countedQuantityKg;
        this.countedPieces = countedPieces;
        this.unitCostPerKg = unitCostPerKg;
        this.effectiveDate = effectiveDate;
        this.reason = reason;
        this.actorUserId = actorUserId;
    }

    public Long getId() { return id; }
}
