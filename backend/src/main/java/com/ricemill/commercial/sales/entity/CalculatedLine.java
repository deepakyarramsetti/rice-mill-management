package com.ricemill.commercial.sales.entity;

import com.ricemill.commercial.sales.dto.OrderLineRequest;
import java.math.BigDecimal;

public record CalculatedLine(int lineNumber, OrderLineRequest request, Product product,
                              BigDecimal taxRate, BigDecimal taxable, BigDecimal taxAmount, BigDecimal lineTotal) {}
