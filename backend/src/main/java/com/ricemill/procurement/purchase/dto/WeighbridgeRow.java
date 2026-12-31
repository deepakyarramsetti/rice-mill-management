package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public record WeighbridgeRow(long purchaseId, String purchaseNumber, LocalDate purchaseDate, String status,
                             String vehicleNumber, String supplierCode, String supplierName,
                             String firstWeighmentNumber, String firstWeightType, BigDecimal firstWeightKg,
                             Instant firstWeighedAt, String firstOperator, String firstRemarks,
                             String secondWeighmentNumber, String secondWeightType, BigDecimal secondWeightKg,
                             Instant secondWeighedAt, String secondOperator, String secondRemarks,
                             BigDecimal grossWeightKg, BigDecimal tareWeightKg, BigDecimal netWeightKg) {}
