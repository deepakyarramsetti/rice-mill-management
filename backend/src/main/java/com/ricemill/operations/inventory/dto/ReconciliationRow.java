package com.ricemill.operations.inventory.dto;

import java.math.BigDecimal;

public record ReconciliationRow(StockRow stock, BigDecimal ledgerQuantity, BigDecimal difference) {}
