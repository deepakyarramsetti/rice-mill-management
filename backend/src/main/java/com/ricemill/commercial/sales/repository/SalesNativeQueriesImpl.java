package com.ricemill.commercial.sales.repository;

import com.ricemill.commercial.persistence.NativeQuerySupport;
import com.ricemill.commercial.sales.dto.DispatchSummary;
import com.ricemill.commercial.sales.dto.InvoiceSummary;
import com.ricemill.commercial.sales.dto.OrderSummary;
import java.time.LocalDate;
import java.util.List;

public class SalesNativeQueriesImpl extends NativeQuerySupport implements SalesNativeQueries {
    @Override
    protected String sql(String key) {
        return SalesSqlCatalog.sql(key);
    }

    @Override
    public List<OrderSummary> findOrderSummaries(long millId, LocalDate fromDate, LocalDate toDate) {
        return query("Q008", (row, index) -> new OrderSummary(
                row.getLong("id"),
                row.getString("order_number"),
                row.getString("customer_name"),
                row.getDate("order_date").toLocalDate(),
                row.getString("status"),
                row.getBigDecimal("total_amount"),
                row.getLong("invoice_count")),
            millId, fromDate, fromDate, toDate, toDate);
    }

    @Override
    public List<InvoiceSummary> findInvoiceSummaries(long millId) {
        return query("Q020", (row, index) -> new InvoiceSummary(
                row.getLong("id"),
                row.getString("invoice_number"),
                row.getDate("invoice_date") == null ? null : row.getDate("invoice_date").toLocalDate(),
                row.getString("customer_name"),
                row.getBigDecimal("total_amount"),
                row.getString("status"),
                row.getString("dispatch_number")),
            millId);
    }

    @Override
    public List<DispatchSummary> findDispatchSummaries(long millId) {
        return query("Q021", (row, index) -> new DispatchSummary(
                row.getLong("id"),
                row.getString("dispatch_number"),
                row.getDate("dispatch_date").toLocalDate(),
                row.getString("order_number"),
                row.getString("customer_name"),
                row.getString("vehicle_number"),
                row.getString("driver_name"),
                row.getBigDecimal("net_weight_kg"),
                row.getString("eway_bill_number"),
                row.getString("invoice_number"),
                row.getBigDecimal("total_amount")),
            millId);
    }
}
