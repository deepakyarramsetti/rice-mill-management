package com.ricemill.operations.inventory.entity;

import java.io.Serializable;
import java.util.Objects;

public class PackagingBalanceKey implements Serializable {
    private long millId;
    private long warehouseId;
    private long packagingId;

    protected PackagingBalanceKey() {}

    public PackagingBalanceKey(long millId, long warehouseId, long packagingId) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.packagingId = packagingId;
    }

    public long getMillId() { return millId; }
    public long getWarehouseId() { return warehouseId; }
    public long getPackagingId() { return packagingId; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof PackagingBalanceKey that)) return false;
        return millId == that.millId && warehouseId == that.warehouseId && packagingId == that.packagingId;
    }

    @Override public int hashCode() { return Objects.hash(millId, warehouseId, packagingId); }
}
