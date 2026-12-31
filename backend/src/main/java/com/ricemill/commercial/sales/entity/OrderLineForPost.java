package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record OrderLineForPost(long id, long productId, String productCode, String productName,
                                long warehouseId, String warehouseName,
                                BigDecimal ordered, BigDecimal dispatched, BigDecimal rate, BigDecimal discount,
                                BigDecimal dispatchedDiscount, String hsnCode, BigDecimal taxRate) {}
