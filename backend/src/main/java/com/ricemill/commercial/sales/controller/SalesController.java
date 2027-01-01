package com.ricemill.commercial.sales.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.commercial.sales.dto.CancelOrderRequest;
import com.ricemill.commercial.sales.dto.CreateOrderRequest;
import com.ricemill.commercial.sales.dto.CreateReturnRequest;
import com.ricemill.commercial.sales.dto.DispatchRequest;
import com.ricemill.commercial.sales.dto.DispatchResult;
import com.ricemill.commercial.sales.dto.DispatchSummary;
import com.ricemill.commercial.sales.dto.InvoiceDetail;
import com.ricemill.commercial.sales.dto.InvoiceSummary;
import com.ricemill.commercial.sales.dto.Lookups;
import com.ricemill.commercial.sales.dto.MillState;
import com.ricemill.commercial.sales.dto.MillStateRequest;
import com.ricemill.commercial.sales.dto.OrderDetail;
import com.ricemill.commercial.sales.dto.OrderSummary;
import com.ricemill.commercial.sales.dto.ReturnResult;
import com.ricemill.commercial.sales.dto.UpdateInvoiceDraftRequest;
import com.ricemill.commercial.sales.dto.CancelDispatchRequest;
import com.ricemill.commercial.sales.service.SalesService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/sales")
public class SalesController {
    private final SalesService service;

    public SalesController(SalesService service) {
        this.service = service;
    }

    @GetMapping("/lookups")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<Lookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @PutMapping("/mill-state")
    @PreAuthorize("hasAuthority('USER_MANAGE')")
    public ApiResponse<MillState> setMillState(@Valid @RequestBody MillStateRequest request) {
        return ApiResponse.success(service.setMillState(request.stateCode()));
    }

    @GetMapping("/orders")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<List<OrderSummary>> orders(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate
    ) {
        return ApiResponse.success(service.orders(fromDate, toDate));
    }

    @GetMapping("/orders/{id}")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<OrderDetail> order(@PathVariable long id) {
        return ApiResponse.success(service.order(id));
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAuthority('SALES_CREATE')")
    public ApiResponse<OrderDetail> createOrder(@Valid @RequestBody CreateOrderRequest request) {
        return ApiResponse.success(service.createOrder(request));
    }

    @PostMapping("/orders/{id}/cancel")
    @PreAuthorize("hasAuthority('SALES_CREATE')")
    public ApiResponse<OrderDetail> cancelOrder(
        @PathVariable long id, @Valid @RequestBody CancelOrderRequest request
    ) {
        return ApiResponse.success(service.cancelOrder(id, request.reason()));
    }

    @PostMapping("/orders/{id}/dispatches")
    @PreAuthorize("hasAuthority('DISPATCH_COMPLETE')")
    public ApiResponse<DispatchResult> dispatch(
        @PathVariable long id, @Valid @RequestBody DispatchRequest request
    ) {
        return ApiResponse.success(service.dispatch(id, request));
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<List<InvoiceSummary>> invoices() {
        return ApiResponse.success(service.invoices());
    }

    @GetMapping("/dispatches")
    @PreAuthorize("hasAuthority('DISPATCH_VIEW')")
    public ApiResponse<List<DispatchSummary>> dispatches() {
        return ApiResponse.success(service.dispatches());
    }

    @GetMapping("/invoices/{id}")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<InvoiceDetail> invoice(@PathVariable long id) {
        return ApiResponse.success(service.invoiceDetail(id));
    }

    @PutMapping("/invoices/{id}/draft")
    @PreAuthorize("hasAuthority('SALES_CREATE')")
    public ApiResponse<InvoiceDetail> updateDraft(
        @PathVariable long id, @Valid @RequestBody UpdateInvoiceDraftRequest request
    ) {
        return ApiResponse.success(service.updateDraftInvoice(id, request));
    }

    @PostMapping("/invoices/{id}/finalize")
    @PreAuthorize("hasAuthority('SALES_INVOICE_FINALIZE')")
    public ApiResponse<InvoiceDetail> finalizeInvoice(@PathVariable long id) {
        return ApiResponse.success(service.finalizeInvoice(id));
    }

    @PostMapping("/dispatches/{id}/cancel")
    @PreAuthorize("hasAuthority('DISPATCH_COMPLETE')")
    public ApiResponse<InvoiceDetail> cancelDispatch(
        @PathVariable long id, @Valid @RequestBody CancelDispatchRequest request
    ) {
        return ApiResponse.success(service.cancelDispatch(id, request.reason()));
    }

    @PostMapping("/invoices/{id}/returns")
    @PreAuthorize("hasAuthority('SALES_RETURN')")
    public ApiResponse<ReturnResult> returnStock(
        @PathVariable long id, @Valid @RequestBody CreateReturnRequest request
    ) {
        return ApiResponse.success(service.returnStock(id, request));
    }





}
