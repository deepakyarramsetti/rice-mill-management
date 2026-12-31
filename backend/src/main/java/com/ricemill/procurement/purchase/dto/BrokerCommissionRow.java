package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BrokerCommissionRow(long id, long purchaseId, String purchaseNumber, LocalDate purchaseDate,
                                  String vehicleNumber, String brokerCode, String brokerName, String supplierName,
                                  String commissionBasis, BigDecimal commissionRate, BigDecimal calculationBase,
                                  BigDecimal commissionAmount, String status) {}
