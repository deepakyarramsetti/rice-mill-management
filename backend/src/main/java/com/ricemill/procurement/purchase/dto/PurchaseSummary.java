package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseSummary(long id, String purchaseNumber, LocalDate purchaseDate, String supplierCode,
                              String supplierName, String vehicleNumber, BigDecimal expectedQuantityKg,
                              BigDecimal netWeightKg, BigDecimal payableAmount, String status) {}
