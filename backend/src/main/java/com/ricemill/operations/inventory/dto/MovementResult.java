package com.ricemill.operations.inventory.dto;

import java.math.BigDecimal;

public record MovementResult(long id, String movementNumber, String inventoryType, BigDecimal quantityKg,
                             Long quantityPieces, BigDecimal destinationBalance) {}
