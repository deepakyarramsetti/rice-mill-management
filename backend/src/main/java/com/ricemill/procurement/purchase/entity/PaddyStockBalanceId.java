package com.ricemill.procurement.purchase.entity;

import java.io.Serializable;
import java.util.Objects;

public class PaddyStockBalanceId implements Serializable {
    private Long millId;
    private Long warehouseId;
    private Long varietyId;
    private Long lotId;

    public PaddyStockBalanceId() {}

    public PaddyStockBalanceId(Long millId, Long warehouseId, Long varietyId, Long lotId) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.varietyId = varietyId;
        this.lotId = lotId;
    }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PaddyStockBalanceId that)) return false;
        return Objects.equals(millId, that.millId) && Objects.equals(warehouseId, that.warehouseId)
            && Objects.equals(varietyId, that.varietyId) && Objects.equals(lotId, that.lotId);
    }

    @Override public int hashCode() { return Objects.hash(millId, warehouseId, varietyId, lotId); }
}
