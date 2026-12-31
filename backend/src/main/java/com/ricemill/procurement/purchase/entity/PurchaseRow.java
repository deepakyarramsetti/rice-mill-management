package com.ricemill.procurement.purchase.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PurchaseRow(long id, String purchaseNumber, LocalDate purchaseDate, long supplierId, Long brokerId,
                           String vehicleNumber, String driverName, String driverMobile, BigDecimal expectedQuantityKg,
                           String status, String remarks, String rejectionReason, Long unloadWarehouseId,
                           BigDecimal grossWeightKg, BigDecimal tareWeightKg, BigDecimal netWeightKg,
                           BigDecimal weightDeductionKg, BigDecimal qualityRateDeduction, BigDecimal baseAmount,
                           BigDecimal chargeAmount, BigDecimal deductionAmount, BigDecimal payableAmount) {}
