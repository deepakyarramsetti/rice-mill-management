package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;

public record ProductStock(
    long agreementId, String agreementNumber, String ownerName, long warehouseId, String warehouseName,
    long productId, String productCode, String productName, BigDecimal quantityKg
) {}
