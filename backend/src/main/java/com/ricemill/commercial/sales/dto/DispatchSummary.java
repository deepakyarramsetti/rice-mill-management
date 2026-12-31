package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DispatchSummary(long id, String dispatchNumber, LocalDate dispatchDate, String orderNumber,
                              String customerName, String vehicleNumber, String driverName, BigDecimal netWeightKg,
                              String ewayBillNumber, String invoiceNumber, BigDecimal invoiceTotal) {}
