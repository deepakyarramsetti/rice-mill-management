package com.ricemill.reporting.registers.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RegisterRow(
    LocalDate date,
    String documentNumber,
    String partyName,
    String productName,
    String warehouseName,
    BigDecimal quantity,
    String unit,
    BigDecimal amount,
    String status,
    String invoiceStatus,
    BigDecimal openingQuantity,
    BigDecimal inwardQuantity,
    BigDecimal outwardQuantity,
    BigDecimal closingQuantity
) {}
