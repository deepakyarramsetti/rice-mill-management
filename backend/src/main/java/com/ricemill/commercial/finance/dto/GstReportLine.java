package com.ricemill.commercial.finance.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record GstReportLine(String documentType, String documentNumber, String invoiceNumber,
                            LocalDate documentDate, String customerName, String customerGstin, String supplyType,
                            String placeOfSupplyStateCode, String hsnCode, BigDecimal quantityKg,
                            BigDecimal taxRate, BigDecimal taxableAmount, BigDecimal cgstAmount,
                            BigDecimal sgstAmount, BigDecimal igstAmount, BigDecimal totalAmount) {}
