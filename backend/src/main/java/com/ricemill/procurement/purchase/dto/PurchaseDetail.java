package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record PurchaseDetail(long id, String purchaseNumber, LocalDate purchaseDate, long supplierId,
                             String supplierCode, String supplierName, String supplierType, Long brokerId, String brokerCode,
                             String brokerName, String vehicleNumber, String driverName, String driverMobile,
                             BigDecimal expectedQuantityKg, String status, String remarks, String rejectionReason,
                             Long unloadWarehouseId, String warehouseCode, String warehouseName,
                             BigDecimal grossWeightKg, BigDecimal tareWeightKg, BigDecimal netWeightKg,
                             BigDecimal weightDeductionKg, BigDecimal qualityRateDeduction,
                             BigDecimal baseAmount, BigDecimal chargeAmount, BigDecimal deductionAmount,
                             BigDecimal payableAmount, String brokerCommissionBasis, BigDecimal brokerCommissionRate,
                             BigDecimal brokerCommissionBase, BigDecimal brokerCommissionAmount,
                             String brokerCommissionStatus, List<PurchaseItemDto> items, List<WeighmentSummary> weighments,
                             QualityInspection qualityInspection, List<PurchaseChargeDto> charges,
                             List<PaddyLotDto> lots) {}
