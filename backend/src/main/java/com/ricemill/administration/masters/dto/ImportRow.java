package com.ricemill.administration.masters.dto;

import java.math.BigDecimal;
import java.util.List;

public record ImportRow(int rowNumber, String balanceType, String masterType, String masterCode,
                        BigDecimal amount, String direction, BigDecimal quantityKg, Long bagCount, Long pieces,
                        String warehouseCode, List<String> errors, Long masterId, Long warehouseId) {}
