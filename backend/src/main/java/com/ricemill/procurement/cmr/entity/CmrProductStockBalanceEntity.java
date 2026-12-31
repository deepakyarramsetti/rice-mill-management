package com.ricemill.procurement.cmr.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.math.BigDecimal;

@Entity
@Table(name = "cmr_product_stock_balances")
@IdClass(CmrProductStockBalanceId.class)
public class CmrProductStockBalanceEntity {
    @Id
    @Column(name = "mill_id")
    private Long millId;

    @Id
    @Column(name = "agreement_id")
    private Long agreementId;

    @Id
    @Column(name = "warehouse_id")
    private Long warehouseId;

    @Id
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "quantity_kg", nullable = false)
    private BigDecimal quantityKg;

    protected CmrProductStockBalanceEntity() {}

    public CmrProductStockBalanceEntity(long millId, long agreementId, long warehouseId,
                                        long productId, BigDecimal quantityKg) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.warehouseId = warehouseId;
        this.productId = productId;
        this.quantityKg = quantityKg;
    }

    public long getMillId() { return millId; }
    public long getAgreementId() { return agreementId; }
    public long getWarehouseId() { return warehouseId; }
    public long getProductId() { return productId; }
    public BigDecimal getQuantityKg() { return quantityKg; }
    public void setQuantityKg(BigDecimal quantityKg) { this.quantityKg = quantityKg; }
}
