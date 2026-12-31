package com.ricemill.operations.inventory.entity;

import java.io.Serializable;
import java.util.Objects;

public class PaddyStockBalanceId implements Serializable {
    private long millId;
    private long warehouseId;
    private long varietyId;
    private long lotId;

    protected PaddyStockBalanceId() {}

    public PaddyStockBalanceId(long millId, long warehouseId, long varietyId, long lotId) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.varietyId = varietyId;
        this.lotId = lotId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PaddyStockBalanceId that)) return false;
        return millId == that.millId && warehouseId == that.warehouseId && varietyId == that.varietyId
            && lotId == that.lotId;
    }

    @Override
    public int hashCode() {
        return Objects.hash(millId, warehouseId, varietyId, lotId);
    }
}
