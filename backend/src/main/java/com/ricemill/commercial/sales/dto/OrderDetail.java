package com.ricemill.commercial.sales.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OrderDetail(long id, String orderNumber, long customerId, String customerName, LocalDate orderDate,
                          String status, BigDecimal totalAmount, BigDecimal dispatchedQuantityKg, List<OrderLine> lines) {}
