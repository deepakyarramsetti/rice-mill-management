package com.ricemill.procurement.cmr.dto;

import java.math.BigDecimal;

public record Entitlement(String outputCategory, BigDecimal clientPercent) {}
