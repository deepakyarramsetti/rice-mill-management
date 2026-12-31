package com.ricemill.operations.production.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.operations.production.dto.BatchDetail;
import com.ricemill.operations.production.dto.BatchSummary;
import com.ricemill.operations.production.dto.CancelBatchRequest;
import com.ricemill.operations.production.dto.CompleteBatchRequest;
import com.ricemill.operations.production.dto.CreateBatchRequest;
import com.ricemill.operations.production.dto.ExpenseListRequest;
import com.ricemill.operations.production.dto.Lookups;
import com.ricemill.operations.production.dto.OutputListRequest;
import com.ricemill.operations.production.dto.ProductionReport;
import com.ricemill.operations.production.service.ProductionService;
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
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/production")
public class ProductionController {
    private final ProductionService service;

    public ProductionController(ProductionService service) {
        this.service = service;
    }

    @GetMapping("/lookups")
    @PreAuthorize("hasAuthority('PRODUCTION_VIEW')")
    public ApiResponse<Lookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('PRODUCTION_VIEW')")
    public ApiResponse<List<BatchSummary>> list(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "100") @Min(1) @Max(500) int limit
    ) {
        return ApiResponse.success(service.list(fromDate, toDate, limit));
    }

    @GetMapping("/reports")
    @PreAuthorize("hasAuthority('PRODUCTION_REPORT_VIEW')")
    public ApiResponse<List<ProductionReport>> report(
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "500") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.report(fromDate, toDate, limit));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('PRODUCTION_VIEW')")
    public ApiResponse<BatchDetail> get(@PathVariable long id) {
        return ApiResponse.success(service.get(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ApiResponse<BatchDetail> create(@Valid @RequestBody CreateBatchRequest request) {
        return ApiResponse.success(service.create(request));
    }

    @PutMapping("/{id}/outputs")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ApiResponse<BatchDetail> saveOutputs(
        @PathVariable long id, @Valid @RequestBody OutputListRequest request
    ) {
        return ApiResponse.success(service.saveOutputs(id, request.outputs()));
    }

    @PutMapping("/{id}/expenses")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ApiResponse<BatchDetail> saveExpenses(
        @PathVariable long id, @Valid @RequestBody ExpenseListRequest request
    ) {
        return ApiResponse.success(service.saveExpenses(id, request.expenses()));
    }

    @PostMapping("/{id}/complete")
    @PreAuthorize("hasAuthority('PRODUCTION_COMPLETE')")
    public ApiResponse<BatchDetail> complete(
        @PathVariable long id, @Valid @RequestBody CompleteBatchRequest request
    ) {
        return ApiResponse.success(service.complete(id, request));
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('PRODUCTION_CREATE')")
    public ApiResponse<BatchDetail> cancel(
        @PathVariable long id, @Valid @RequestBody CancelBatchRequest request
    ) {
        return ApiResponse.success(service.cancel(id, request.reason()));
    }





}
