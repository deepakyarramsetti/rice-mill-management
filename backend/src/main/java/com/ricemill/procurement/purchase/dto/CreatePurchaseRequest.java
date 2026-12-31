package com.ricemill.procurement.purchase.dto;

import java.time.LocalDate;
import java.util.List;

public record CreatePurchaseRequest(LocalDate purchaseDate, long supplierId, Long brokerId, String vehicleNumber,
                                    String driverName, String driverMobile, String remarks,
                                    List<PurchaseItemRequest> items, List<String> chargeCodes,
                                    List<PurchaseChargeValueRequest> chargeValues) {}
