package com.ricemill.commercial.finance.repository;

import com.ricemill.commercial.finance.dto.AgeingSummary;
import com.ricemill.commercial.finance.dto.CashBookEntry;
import com.ricemill.commercial.finance.dto.DocumentBalance;
import com.ricemill.commercial.finance.dto.ExpenseSummary;
import com.ricemill.commercial.finance.dto.GstReportLine;
import com.ricemill.commercial.finance.dto.OutstandingSummary;
import com.ricemill.commercial.finance.dto.PaymentSummary;
import com.ricemill.commercial.finance.entity.GstTotals;
import com.ricemill.commercial.persistence.NativeQuerySupport;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

public class FinanceNativeQueriesImpl extends NativeQuerySupport implements FinanceNativeQueries {
    @Override
    protected String sql(String key) {
        return FinanceSqlCatalog.sql(key);
    }

    @Override
    public List<PaymentSummary> findSupplierPayments(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q003", (rs, row) -> new PaymentSummary(rs.getLong("id"), rs.getLong("party_id"), rs.getString("payment_number"),
            rs.getString("party_name"), rs.getDate("payment_date").toLocalDate(), rs.getBigDecimal("amount"), rs.getString("payment_mode"),
            rs.getString("reference_number"), rs.getBigDecimal("allocated_amount"),
            rs.getBigDecimal("amount").subtract(rs.getBigDecimal("allocated_amount")).setScale(4, RoundingMode.HALF_UP)),
            millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Override
    public List<DocumentBalance> findSupplierPayables(long millId, long supplierId) {
        return query("Q004", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("purchase_number"),
            rs.getDate("purchase_date").toLocalDate(), rs.getBigDecimal("payable_amount"), rs.getBigDecimal("outstanding")),
            millId, supplierId);
    }

    @Override
    public List<PaymentSummary> findBrokerPayments(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q006", (rs, row) -> new PaymentSummary(rs.getLong("id"), rs.getLong("party_id"), rs.getString("payment_number"),
            rs.getString("party_name"), rs.getDate("payment_date").toLocalDate(), rs.getBigDecimal("amount"), rs.getString("payment_mode"),
            rs.getString("reference_number"), rs.getBigDecimal("allocated_amount"),
            rs.getBigDecimal("amount").subtract(rs.getBigDecimal("allocated_amount")).setScale(4, RoundingMode.HALF_UP)),
            millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Override
    public List<DocumentBalance> findBrokerPayables(long millId, long brokerId) {
        return query("Q007", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("purchase_number"),
            rs.getDate("purchase_date").toLocalDate(), rs.getBigDecimal("commission_amount"), rs.getBigDecimal("outstanding")),
            millId, brokerId);
    }

    @Override
    public List<PaymentSummary> findCustomerReceipts(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q009", (rs, row) -> new PaymentSummary(rs.getLong("id"), rs.getLong("party_id"), rs.getString("payment_number"),
            rs.getString("party_name"), rs.getDate("payment_date").toLocalDate(), rs.getBigDecimal("amount"), rs.getString("payment_mode"),
            rs.getString("reference_number"), rs.getBigDecimal("allocated_amount"),
            rs.getBigDecimal("amount").subtract(rs.getBigDecimal("allocated_amount")).setScale(4, RoundingMode.HALF_UP)),
            millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Override
    public List<DocumentBalance> findCustomerReceivables(long millId, long customerId) {
        return query("Q010", (rs, row) -> new DocumentBalance(rs.getLong("id"), rs.getString("invoice_number"),
            rs.getDate("invoice_date").toLocalDate(), rs.getBigDecimal("total_amount"), rs.getBigDecimal("outstanding")),
            millId, customerId);
    }

    @Override
    public List<ExpenseSummary> findExpenses(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q013", (rs, row) -> {
            Long productionBatchId = rs.getLong("production_batch_id");
            if (rs.wasNull()) productionBatchId = null;
            return new ExpenseSummary(rs.getLong("id"), rs.getString("expense_number"),
                rs.getDate("expense_date").toLocalDate(), rs.getString("category"), rs.getBigDecimal("amount"),
                rs.getString("payment_mode"), rs.getString("vendor"), rs.getString("description"), rs.getString("remarks"),
                productionBatchId, rs.getString("batch_number"));
        }, millId, fromDate, fromDate, toDate, toDate, limit);
    }

    @Override
    public List<OutstandingSummary> findSupplierOutstanding(long millId) {
        return query("Q014", (rs, row) -> new OutstandingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("balance")), millId, millId, millId, millId);
    }

    @Override
    public List<OutstandingSummary> findCustomerOutstanding(long millId) {
        return query("Q015", (rs, row) -> new OutstandingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("balance")), millId, millId, millId, millId);
    }

    @Override
    public List<AgeingSummary> findSupplierAgeing(long millId, LocalDate asOf) {
        return query("Q019", (rs, row) -> new AgeingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("bucket_0_30"), rs.getBigDecimal("bucket_31_60"), rs.getBigDecimal("bucket_61_90"),
            rs.getBigDecimal("bucket_90_plus")), asOf, millId, millId, millId, asOf, millId, millId);
    }

    @Override
    public List<AgeingSummary> findCustomerAgeing(long millId, LocalDate asOf) {
        return query("Q020", (rs, row) -> new AgeingSummary(rs.getLong("id"), rs.getString("code"), rs.getString("name"),
            rs.getBigDecimal("bucket_0_30"), rs.getBigDecimal("bucket_31_60"), rs.getBigDecimal("bucket_61_90"),
            rs.getBigDecimal("bucket_90_plus")), asOf, millId, millId, millId, asOf, millId, millId);
    }

    @Override
    public List<CashBookEntry> findCashBookEntries(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q016", (rs, row) -> new CashBookEntry(rs.getLong("id"), rs.getDate("entry_date").toLocalDate(),
            rs.getString("entry_type"), rs.getString("reference"), rs.getString("party_name"),
            rs.getString("payment_mode"), rs.getBigDecimal("debit"), rs.getBigDecimal("credit")),
            millId, millId, millId, millId, millId, fromDate, toDate, limit);
    }

    @Override
    public GstTotals findGstTotals(long millId, LocalDate fromDate, LocalDate toDate) {
        return queryForObject("Q017", (rs, row) -> new GstTotals(rs.getLong("line_count"), rs.getBigDecimal("taxable_amount"),
            rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"), rs.getBigDecimal("igst_amount"),
            rs.getBigDecimal("total_amount")), millId, fromDate, toDate, millId, fromDate, toDate);
    }

    @Override
    public List<GstReportLine> findGstReportLines(long millId, LocalDate fromDate, LocalDate toDate, int limit) {
        return query("Q018", (rs, row) -> new GstReportLine(rs.getString("document_type"), rs.getString("document_number"),
            rs.getString("invoice_number"), rs.getDate("document_date").toLocalDate(), rs.getString("customer_name"),
            rs.getString("customer_gstin"), rs.getString("supply_type"), rs.getString("customer_state_code"),
            rs.getString("hsn_code"), rs.getBigDecimal("quantity_kg"), rs.getBigDecimal("tax_rate"),
            rs.getBigDecimal("taxable_amount"), rs.getBigDecimal("cgst_amount"), rs.getBigDecimal("sgst_amount"),
            rs.getBigDecimal("igst_amount"), rs.getBigDecimal("total_amount")),
            millId, fromDate, toDate, millId, fromDate, toDate, limit);
    }

    @Override
    public BigDecimal findOutstandingExposure(long millId, long customerId) {
        return queryForObject("Q039", BigDecimal.class, millId, customerId, millId, customerId);
    }
}
