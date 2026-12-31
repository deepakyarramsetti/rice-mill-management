package com.ricemill.procurement.purchase.adapter;

import java.math.BigDecimal;

public interface WeighbridgeAdapter {
    WeighmentReading capture(BigDecimal weightKg, String weightType);

    record WeighmentReading(BigDecimal weightKg, String weightType) {}
}
