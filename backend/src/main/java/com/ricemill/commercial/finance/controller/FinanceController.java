package com.ricemill.commercial.finance.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.commercial.finance.dto.AgeingSummary;
import com.ricemill.commercial.finance.dto.AllocationListRequest;
import com.ricemill.commercial.finance.dto.BrokerPaymentRequest;
import com.ricemill.commercial.finance.dto.CashBookEntry;
import com.ricemill.commercial.finance.dto.CustomerReceiptRequest;
import com.ricemill.commercial.finance.dto.DocumentBalance;
import com.ricemill.commercial.finance.dto.ExpenseRequest;
import com.ricemill.commercial.finance.dto.ExpenseSummary;
import com.ricemill.commercial.finance.dto.GstReport;
import com.ricemill.commercial.finance.dto.Lookups;
import com.ricemill.commercial.finance.dto.OutstandingSummary;
import com.ricemill.commercial.finance.dto.PaymentSummary;
import com.ricemill.commercial.finance.dto.SupplierPaymentRequest;
import com.ricemill.commercial.finance.service.FinanceService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/finance")
public class FinanceController {
    private final FinanceService service;

    public FinanceController(FinanceService service) {
        this.service = service;
    }

    @GetMapping("/lookups")
    @PreAuthorize("hasAnyAuthority('PAYMENT_RECORD', 'REPORT_VIEW_FINANCIAL', 'EXPENSE_MANAGE', "
        + "'SUPPLIER_PAYMENT_RECORD', 'BROKER_PAYMENT_RECORD', 'CUSTOMER_RECEIPT_RECORD')")
    public ApiResponse<Lookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @PostMapping("/supplier-payments")
    @PreAuthorize("hasAuthority('SUPPLIER_PAYMENT_RECORD')")
    public ApiResponse<PaymentSummary> supplierPayment(
        @Valid @RequestBody SupplierPaymentRequest request
    ) {
        return ApiResponse.success(service.createSupplierPayment(request));
    }

    @GetMapping("/supplier-payments")
    @PreAuthorize("hasAnyAuthority('SUPPLIER_PAYMENT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<PaymentSummary>> supplierPayments(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "1000") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.supplierPayments(fromDate, toDate, limit));
    }

    @GetMapping("/supplier-payables")
    @PreAuthorize("hasAnyAuthority('SUPPLIER_PAYMENT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<DocumentBalance>> supplierPayables(@RequestParam long supplierId) {
        return ApiResponse.success(service.supplierPayables(supplierId));
    }

    @PostMapping("/supplier-payments/{id}/allocations")
    @PreAuthorize("hasAuthority('SUPPLIER_PAYMENT_RECORD')")
    public ApiResponse<PaymentSummary> allocateSupplierPayment(
        @PathVariable long id, @Valid @RequestBody AllocationListRequest request
    ) {
        return ApiResponse.success(service.allocateSupplierPayment(id, request.allocations()));
    }

    @PostMapping("/broker-payments")
    @PreAuthorize("hasAuthority('BROKER_PAYMENT_RECORD')")
    public ApiResponse<PaymentSummary> brokerPayment(
        @Valid @RequestBody BrokerPaymentRequest request
    ) {
        return ApiResponse.success(service.createBrokerPayment(request));
    }

    @GetMapping("/broker-payments")
    @PreAuthorize("hasAnyAuthority('BROKER_PAYMENT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<PaymentSummary>> brokerPayments(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "1000") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.brokerPayments(fromDate, toDate, limit));
    }

    @GetMapping("/broker-payables")
    @PreAuthorize("hasAnyAuthority('BROKER_PAYMENT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<DocumentBalance>> brokerPayables(@RequestParam long brokerId) {
        return ApiResponse.success(service.brokerPayables(brokerId));
    }

    @PostMapping("/broker-payments/{id}/allocations")
    @PreAuthorize("hasAuthority('BROKER_PAYMENT_RECORD')")
    public ApiResponse<PaymentSummary> allocateBrokerPayment(
        @PathVariable long id, @Valid @RequestBody AllocationListRequest request
    ) {
        return ApiResponse.success(service.allocateBrokerPayment(id, request.allocations()));
    }

    @PostMapping("/customer-receipts")
    @PreAuthorize("hasAuthority('CUSTOMER_RECEIPT_RECORD')")
    public ApiResponse<PaymentSummary> customerReceipt(
        @Valid @RequestBody CustomerReceiptRequest request
    ) {
        return ApiResponse.success(service.createCustomerReceipt(request));
    }

    @GetMapping("/customer-receipts")
    @PreAuthorize("hasAnyAuthority('CUSTOMER_RECEIPT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<PaymentSummary>> customerReceipts(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "1000") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.customerReceipts(fromDate, toDate, limit));
    }

    @GetMapping("/customer-receivables")
    @PreAuthorize("hasAnyAuthority('CUSTOMER_RECEIPT_RECORD', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<DocumentBalance>> customerReceivables(@RequestParam long customerId) {
        return ApiResponse.success(service.customerReceivables(customerId));
    }

    @PostMapping("/customer-receipts/{id}/allocations")
    @PreAuthorize("hasAuthority('CUSTOMER_RECEIPT_RECORD')")
    public ApiResponse<PaymentSummary> allocateCustomerReceipt(
        @PathVariable long id, @Valid @RequestBody AllocationListRequest request
    ) {
        return ApiResponse.success(service.allocateCustomerReceipt(id, request.allocations()));
    }

    @PostMapping("/expenses")
    @PreAuthorize("hasAuthority('EXPENSE_MANAGE')")
    public ApiResponse<ExpenseSummary> expense(@Valid @RequestBody ExpenseRequest request) {
        return ApiResponse.success(service.createExpense(request));
    }

    @GetMapping("/expenses")
    @PreAuthorize("hasAnyAuthority('EXPENSE_MANAGE', 'REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<ExpenseSummary>> expenses(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "1000") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.expenses(fromDate, toDate, limit));
    }

    @GetMapping("/outstanding/suppliers")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<OutstandingSummary>> supplierOutstanding() {
        return ApiResponse.success(service.supplierOutstanding());
    }

    @GetMapping("/outstanding/customers")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<OutstandingSummary>> customerOutstanding() {
        return ApiResponse.success(service.customerOutstanding());
    }

    @GetMapping("/ageing/suppliers")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<AgeingSummary>> supplierAgeing(
        @RequestParam(required = false) LocalDate asOf
    ) {
        return ApiResponse.success(service.supplierAgeing(asOf));
    }

    @GetMapping("/ageing/customers")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<AgeingSummary>> customerAgeing(
        @RequestParam(required = false) LocalDate asOf
    ) {
        return ApiResponse.success(service.customerAgeing(asOf));
    }

    @GetMapping("/cash-book")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<List<CashBookEntry>> cashBook(
        @RequestParam LocalDate fromDate,
        @RequestParam LocalDate toDate,
        @RequestParam(defaultValue = "1000") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.cashBook(fromDate, toDate, limit));
    }

    @GetMapping("/gst-report")
    @PreAuthorize("hasAuthority('REPORT_VIEW_FINANCIAL')")
    public ApiResponse<GstReport> gstReport(
        @RequestParam LocalDate fromDate,
        @RequestParam LocalDate toDate,
        @RequestParam(defaultValue = "5000") @Min(1) @Max(5000) int limit
    ) {
        return ApiResponse.success(service.gstReport(fromDate, toDate, limit));
    }





}
