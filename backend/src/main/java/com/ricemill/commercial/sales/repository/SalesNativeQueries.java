package com.ricemill.commercial.sales.repository;

import com.ricemill.commercial.persistence.CommercialQueryRepository;
import com.ricemill.commercial.sales.dto.DispatchSummary;
import com.ricemill.commercial.sales.dto.InvoiceSummary;
import com.ricemill.commercial.sales.dto.OrderSummary;
import java.time.LocalDate;
import java.util.List;

public interface SalesNativeQueries extends CommercialQueryRepository {
    List<OrderSummary> findOrderSummaries(long millId, LocalDate fromDate, LocalDate toDate);
    List<InvoiceSummary> findInvoiceSummaries(long millId);
    List<DispatchSummary> findDispatchSummaries(long millId);
}
