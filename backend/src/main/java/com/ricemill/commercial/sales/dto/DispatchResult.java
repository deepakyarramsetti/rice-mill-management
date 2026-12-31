package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;

public record DispatchResult(long id, String dispatchNumber, long invoiceId, String invoiceNumber,
                             BigDecimal netWeightKg, String orderStatus, BigDecimal invoiceTotal) {}
