package com.ricemill.procurement.cmr.entity;

import java.io.Serializable;
import java.util.Objects;

public class CmrProductStockBalanceId implements Serializable {
    private Long millId;
    private Long agreementId;
    private Long warehouseId;
    private Long productId;

    public CmrProductStockBalanceId() {}

    public CmrProductStockBalanceId(Long millId, Long agreementId, Long warehouseId, Long productId) {
        this.millId = millId;
        this.agreementId = agreementId;
        this.warehouseId = warehouseId;
        this.productId = productId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof CmrProductStockBalanceId that)) return false;
        return Objects.equals(millId, that.millId) && Objects.equals(agreementId, that.agreementId)
            && Objects.equals(warehouseId, that.warehouseId) && Objects.equals(productId, that.productId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(millId, agreementId, warehouseId, productId);
    }
}
