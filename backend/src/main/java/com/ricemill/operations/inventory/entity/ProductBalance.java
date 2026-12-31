package com.ricemill.operations.inventory.entity;

import java.math.BigDecimal;

public record ProductBalance(BigDecimal quantity, BigDecimal averageCost) {}
