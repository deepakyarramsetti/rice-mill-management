package com.ricemill.commercial.sales.repository;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ricemill.commercial.sales.controller.SalesController;
import com.ricemill.commercial.sales.dto.CancelDispatchRequest;
import com.ricemill.commercial.sales.dto.UpdateInvoiceDraftRequest;
import com.ricemill.commercial.sales.service.SalesService;
import com.ricemill.commercial.finance.repository.FinanceSqlCatalog;
import java.lang.reflect.Method;
import java.lang.reflect.RecordComponent;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.prepost.PreAuthorize;

class SalesInvoiceDraftWorkflowTest {
    @Test
    void draftEditExposesOnlyRemarksRateAndDiscount() {
        RecordComponent[] components = UpdateInvoiceDraftRequest.class.getRecordComponents();
        assertTrue(java.util.Arrays.stream(components).anyMatch(component -> component.getName().equals("remarks")));
        assertTrue(java.util.Arrays.stream(components).anyMatch(component -> component.getName().equals("lines")));
        assertFalse(java.util.Arrays.stream(components).anyMatch(component -> component.getName().equals("quantity")));
        assertFalse(java.util.Arrays.stream(components).anyMatch(component -> component.getName().equals("customer")));
        assertFalse(java.util.Arrays.stream(components).anyMatch(component -> component.getName().equals("vehicle")));
    }

    @Test
    void draftInvoicesCountTowardCreditLimitButNotGstReports() {
        assertTrue(SalesSqlCatalog.sql("Q039").contains("status IN ('POSTED', 'DRAFT')"));
        assertTrue(FinanceSqlCatalog.sql("Q010").contains("i.status = 'POSTED'"));
        assertTrue(FinanceSqlCatalog.sql("Q015").contains("i.status = 'POSTED'"));
        assertTrue(FinanceSqlCatalog.sql("Q020").contains("i.status = 'POSTED'"));
        assertTrue(FinanceSqlCatalog.sql("Q018").contains("i.status = 'POSTED'"));
        assertTrue(FinanceSqlCatalog.sql("Q017").contains("i.status = 'POSTED'"));
    }

    @Test
    void finalizeUsesInvoiceRowLockNumberDateAndDraftGuard() {
        assertTrue(SalesSqlCatalog.sql("Q046").contains("FOR UPDATE"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("status = 'DRAFT'"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("invoice_number = ?"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("invoice_date = ?"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("customer_state_code = ?"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("mill_state_code = ?"));
        assertTrue(SalesSqlCatalog.sql("Q051").contains("MAX(invoice_date)"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("status = 'DRAFT'"));
    }

    @Test
    void cancellationRestoresStockOrderQuantitiesAndDispatchOnce() {
        assertTrue(SalesSqlCatalog.sql("Q057").contains("FOR UPDATE"));
        assertTrue(SalesSqlCatalog.sql("Q060").contains("dispatched_quantity_kg"));
        assertTrue(SalesSqlCatalog.sql("Q060").contains("dispatched_discount_amount"));
        assertTrue(SalesSqlCatalog.sql("Q058").contains("dl.discount_amount"));
        assertTrue(SalesSqlCatalog.sql("Q061").contains("status = 'CANCELLED'"));
        assertTrue(SalesSqlCatalog.sql("Q063").contains("SALES_DISPATCH_CANCEL"));
        assertTrue(SalesSqlCatalog.sql("Q057").contains("JOIN sales_orders"));
        assertTrue(SalesSqlCatalog.sql("Q057").contains("WHERE i.dispatch_id = ?"));
        assertTrue(SalesSqlCatalog.sql("Q061").contains("status = 'POSTED'"));
        assertTrue(SalesSqlCatalog.sql("Q062").contains("status = 'DRAFT'"));
    }

    @Test
    void dedicatedFinalizePermissionAndCancelPermissionsAreEnforced() throws Exception {
        Method finalize = SalesController.class.getMethod("finalizeInvoice", long.class);
        Method updateDraft = SalesController.class.getMethod("updateDraft", long.class, UpdateInvoiceDraftRequest.class);
        Method cancel = SalesController.class.getMethod("cancelDispatch", long.class, CancelDispatchRequest.class);

        assertTrue(finalize.getAnnotation(PreAuthorize.class).value().contains("SALES_INVOICE_FINALIZE"));
        assertTrue(updateDraft.getAnnotation(PreAuthorize.class).value().contains("SALES_CREATE"));
        assertTrue(cancel.getAnnotation(PreAuthorize.class).value().contains("DISPATCH_COMPLETE"));
    }

    @Test
    void taxSplitsRemainCgstSgstOrIgst() {
        BigDecimal[] intra = SalesService.splitTax(new BigDecimal("10"), new BigDecimal("10"), true);
        assertTrue(intra[3].compareTo(new BigDecimal("5")) == 0);
        assertTrue(intra[4].compareTo(new BigDecimal("5")) == 0);
        BigDecimal[] inter = SalesService.splitTax(new BigDecimal("10"), new BigDecimal("10"), false);
        assertTrue(inter[5].compareTo(new BigDecimal("10")) == 0);
    }

    @Test
    void finalizedInvoicePrintUsesSnapshotsAndLegacyInvoicesDoNotReadLivePartyDetails() {
        String detail = SalesSqlCatalog.sql("Q022");
        String saveSnapshot = SalesSqlCatalog.sql("Q067");
        assertTrue(detail.contains("LEFT JOIN sales_invoice_print_snapshots"));
        assertTrue(detail.contains("WHEN i.status IN ('DRAFT', 'CANCELLED') THEN m.name"));
        assertTrue(detail.contains("ELSE i.customer_gstin END"));
        assertTrue(detail.contains("print_snapshot_available"));
        assertTrue(saveSnapshot.contains("INSERT INTO sales_invoice_print_snapshots"));
        assertTrue(saveSnapshot.contains("JSON_EXTRACT(c.details, '$.address')"));
        assertTrue(saveSnapshot.contains("m.logo_data"));
        assertTrue(saveSnapshot.contains("i.status = 'POSTED'"));
    }

    @Test
    void invoicePrintingRemainsAvailableToSalesViewUsers() throws Exception {
        Method invoice = SalesController.class.getMethod("invoice", long.class);
        String expression = invoice.getAnnotation(PreAuthorize.class).value();
        assertTrue(expression.contains("SALES_VIEW"));
        assertFalse(expression.contains("USER_MANAGE"));
    }

    @Test
    void draftAndFinalStatusAndDraftInsertAreDistinct() {
        assertTrue(SalesSqlCatalog.sql("Q031").contains("'DRAFT'"));
        assertTrue(SalesSqlCatalog.sql("Q054").contains("status = 'POSTED'"));
        assertTrue(SalesSqlCatalog.sql("Q062").contains("status = 'CANCELLED'"));
        assertTrue(SalesSqlCatalog.sql("Q066").contains("JSON_ARRAYAGG"));
        assertTrue(SalesSqlCatalog.sql("Q015").contains("discount_amount"));
        assertTrue(SalesSqlCatalog.sql("Q031").contains("invoice_date"));
    }
}
