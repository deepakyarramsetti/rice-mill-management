package com.ricemill.procurement.purchase.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PreviousPurchaseRate(LocalDate purchaseDate, String purchaseNumber, BigDecimal rate,
                                   String rateUnit, BigDecimal bagWeightKg) {}
