package com.ricemill.operations.inventory.entity;

import java.io.Serializable;
import java.util.Objects;

public class ProductBalanceKey implements Serializable {
    private long millId;
    private long warehouseId;
    private long productId;

    protected ProductBalanceKey() {}

    public ProductBalanceKey(long millId, long warehouseId, long productId) {
        this.millId = millId;
        this.warehouseId = warehouseId;
        this.productId = productId;
    }

    public long getMillId() { return millId; }
    public long getWarehouseId() { return warehouseId; }
    public long getProductId() { return productId; }

    @Override public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ProductBalanceKey that)) return false;
        return millId == that.millId && warehouseId == that.warehouseId && productId == that.productId;
    }

    @Override public int hashCode() { return Objects.hash(millId, warehouseId, productId); }
}
