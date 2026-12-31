package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;

public record ReturnResult(long id, String returnNumber, String invoiceNumber, BigDecimal returnedQuantityKg,
                           BigDecimal creditAmount) {}
