package com.ricemill.commercial.sales.entity;

import java.math.BigDecimal;

public record Customer(long id, String name, String state, String gstin, BigDecimal creditLimit) {}
