package com.ricemill.commercial.finance.repository;

import com.ricemill.commercial.finance.dto.AgeingSummary;
import com.ricemill.commercial.finance.dto.CashBookEntry;
import com.ricemill.commercial.finance.dto.DocumentBalance;
import com.ricemill.commercial.finance.dto.ExpenseSummary;
import com.ricemill.commercial.finance.dto.GstReportLine;
import com.ricemill.commercial.finance.dto.OutstandingSummary;
import com.ricemill.commercial.finance.dto.PaymentSummary;
import com.ricemill.commercial.finance.entity.GstTotals;
import com.ricemill.commercial.persistence.CommercialQueryRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface FinanceNativeQueries extends CommercialQueryRepository {
    List<PaymentSummary> findSupplierPayments(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    List<DocumentBalance> findSupplierPayables(long millId, long supplierId);
    List<PaymentSummary> findBrokerPayments(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    List<DocumentBalance> findBrokerPayables(long millId, long brokerId);
    List<PaymentSummary> findCustomerReceipts(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    List<DocumentBalance> findCustomerReceivables(long millId, long customerId);
    List<ExpenseSummary> findExpenses(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    List<OutstandingSummary> findSupplierOutstanding(long millId);
    List<OutstandingSummary> findCustomerOutstanding(long millId);
    List<AgeingSummary> findSupplierAgeing(long millId, LocalDate asOf);
    List<AgeingSummary> findCustomerAgeing(long millId, LocalDate asOf);
    List<CashBookEntry> findCashBookEntries(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    GstTotals findGstTotals(long millId, LocalDate fromDate, LocalDate toDate);
    List<GstReportLine> findGstReportLines(long millId, LocalDate fromDate, LocalDate toDate, int limit);
    BigDecimal findOutstandingExposure(long millId, long customerId);
}
