package com.ricemill.commercial.sales.entity;

import com.ricemill.commercial.sales.dto.OrderDetail;
import com.ricemill.commercial.sales.dto.OrderLine;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record OrderHeader(long id, String orderNumber, long customerId, String customerName, LocalDate orderDate,
                           String status, BigDecimal totalAmount, BigDecimal dispatchedQuantity, List<OrderLine> lines) {
    public OrderDetail withLines(List<OrderLine> values) {
        return new OrderDetail(id, orderNumber, customerId, customerName, orderDate, status, totalAmount,
            dispatchedQuantity, values);
    }
}
