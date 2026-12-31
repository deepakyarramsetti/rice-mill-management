package com.ricemill.procurement.purchase.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.procurement.purchase.dto.BrokerCommissionRow;
import com.ricemill.procurement.purchase.dto.CancelPurchaseRequest;
import com.ricemill.procurement.purchase.dto.CompletePurchaseRequest;
import com.ricemill.procurement.purchase.dto.CreatePurchaseRequest;
import com.ricemill.procurement.purchase.dto.PaddyStockSummary;
import com.ricemill.procurement.purchase.dto.PaddyStockTransaction;
import com.ricemill.procurement.purchase.dto.PurchaseDetail;
import com.ricemill.procurement.purchase.dto.PurchaseLookups;
import com.ricemill.procurement.purchase.dto.PreviousPurchaseRate;
import com.ricemill.procurement.purchase.dto.PurchasePage;
import com.ricemill.procurement.purchase.dto.QualityInspectionRequest;
import com.ricemill.procurement.purchase.dto.QualityReportRow;
import com.ricemill.procurement.purchase.dto.QualityRule;
import com.ricemill.procurement.purchase.dto.QualityRuleRequest;
import com.ricemill.procurement.purchase.dto.RejectPurchaseRequest;
import com.ricemill.procurement.purchase.dto.UnloadRequest;
import com.ricemill.procurement.purchase.dto.WeighbridgeRow;
import com.ricemill.procurement.purchase.dto.WeighmentRequest;
import com.ricemill.procurement.purchase.dto.WeighmentUpdateRequest;
import com.ricemill.procurement.purchase.service.PurchaseService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/api")
public class PurchaseController {
    private final PurchaseService service;

    public PurchaseController(PurchaseService service) {
        this.service = service;
    }

    @GetMapping("/purchases/lookups")
    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    public ApiResponse<PurchaseLookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @GetMapping("/purchases/rate-reference")
    @PreAuthorize("hasAnyAuthority('PURCHASE_VIEW','PURCHASE_CREATE','PURCHASE_EDIT')")
    public ApiResponse<PreviousPurchaseRate> previousRate(
        @RequestParam long supplierId,
        @RequestParam long varietyId,
        @RequestParam java.time.LocalDate purchaseDate
    ) {
        return ApiResponse.success(service.previousRate(supplierId, varietyId, purchaseDate));
    }

    @GetMapping("/purchases")
    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    public ApiResponse<PurchasePage> list(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "") String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long supplierId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate
    ) {
        return ApiResponse.success(service.list(page, size, search, status, supplierId, fromDate, toDate));
    }

    @GetMapping("/weighbridge")
    @PreAuthorize("hasAuthority('WEIGHMENT_VIEW')")
    public ApiResponse<List<WeighbridgeRow>> weighbridge(
        @RequestParam(defaultValue = "") String search,
        @RequestParam(required = false) String status,
        @RequestParam(required = false) Long supplierId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "100") @Min(1) @Max(500) int limit
    ) {
        return ApiResponse.success(service.weighbridgeList(search, status, supplierId, fromDate, toDate, limit));
    }

    @GetMapping("/purchases/{id}")
    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    public ApiResponse<PurchaseDetail> get(@PathVariable long id) {
        return ApiResponse.success(service.get(id));
    }

    @PostMapping("/purchases")
    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    public ApiResponse<PurchaseDetail> create(
        @Valid @RequestBody CreatePurchaseRequest request
    ) {
        return ApiResponse.success(service.create(request));
    }

    @PutMapping("/purchases/{id}")
    @PreAuthorize("hasAuthority('PURCHASE_EDIT')")
    public ApiResponse<PurchaseDetail> updateDraft(
        @PathVariable long id, @Valid @RequestBody CreatePurchaseRequest request
    ) {
        return ApiResponse.success(service.updateDraft(id, request));
    }

    @PostMapping("/purchases/{id}/arrive")
    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    public ApiResponse<PurchaseDetail> arrive(@PathVariable long id) {
        return ApiResponse.success(service.arrive(id));
    }

    @PostMapping("/purchases/{id}/weighments")
    @PreAuthorize("hasAuthority('WEIGHMENT_RECORD')")
    public ApiResponse<PurchaseDetail> weigh(
        @PathVariable long id, @Valid @RequestBody WeighmentRequest request
    ) {
        return ApiResponse.success(service.recordWeighment(id, request));
    }

    @PutMapping("/purchases/{id}/weighments/{weighmentId}")
    @PreAuthorize("hasAuthority('WEIGHMENT_MODIFY')")
    public ApiResponse<PurchaseDetail> modifyWeighment(
        @PathVariable long id, @PathVariable long weighmentId,
        @Valid @RequestBody WeighmentUpdateRequest request
    ) {
        return ApiResponse.success(service.modifyWeighment(id, weighmentId, request));
    }

    @PostMapping("/purchases/{id}/quality-inspections")
    @PreAuthorize("hasAuthority('QUALITY_INSPECT')")
    public ApiResponse<PurchaseDetail> inspect(
        @PathVariable long id, @Valid @RequestBody QualityInspectionRequest request
    ) {
        return ApiResponse.success(service.inspectQuality(id, request));
    }

    @PostMapping("/purchases/{id}/accept")
    @PreAuthorize("hasAuthority('QUALITY_INSPECT')")
    public ApiResponse<PurchaseDetail> accept(@PathVariable long id) {
        return ApiResponse.success(service.accept(id));
    }

    @PostMapping("/purchases/{id}/reject")
    @PreAuthorize("hasAuthority('QUALITY_INSPECT')")
    public ApiResponse<PurchaseDetail> reject(
        @PathVariable long id, @Valid @RequestBody RejectPurchaseRequest request
    ) {
        return ApiResponse.success(service.reject(id, request));
    }

    @PostMapping("/purchases/{id}/unload")
    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    public ApiResponse<PurchaseDetail> unload(
        @PathVariable long id, @Valid @RequestBody UnloadRequest request
    ) {
        return ApiResponse.success(service.unload(id, request));
    }

    @PostMapping("/purchases/{id}/complete")
    @PreAuthorize("hasAuthority('PURCHASE_CREATE')")
    public ApiResponse<PurchaseDetail> complete(
        @PathVariable long id, @Valid @RequestBody CompletePurchaseRequest request
    ) {
        return ApiResponse.success(service.complete(id, request));
    }

    @PostMapping("/purchases/{id}/cancel")
    @PreAuthorize("hasAuthority('PURCHASE_CANCEL')")
    public ApiResponse<PurchaseDetail> cancel(
        @PathVariable long id, @Valid @RequestBody CancelPurchaseRequest request
    ) {
        return ApiResponse.success(service.cancel(id, request));
    }

    @GetMapping("/stock/paddy")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<List<PaddyStockSummary>> paddyStock(
        @RequestParam(required = false) Long warehouseId,
        @RequestParam(required = false) Long varietyId
    ) {
        return ApiResponse.success(service.paddyStock(warehouseId, varietyId));
    }

    @GetMapping("/stock/paddy/transactions")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<List<PaddyStockTransaction>> paddyStockTransactions(
        @RequestParam(defaultValue = "50") @Min(1) @Max(100) int limit
    ) {
        return ApiResponse.success(service.paddyStockTransactions(limit));
    }

    @GetMapping("/quality-rules")
    @PreAuthorize("hasAuthority('QUALITY_VIEW')")
    public ApiResponse<List<QualityRule>> qualityRules(
        @RequestParam(defaultValue = "false") boolean includeInactive
    ) {
        return ApiResponse.success(service.qualityRules(includeInactive));
    }

    @GetMapping("/quality-inspections")
    @PreAuthorize("hasAuthority('QUALITY_VIEW')")
    public ApiResponse<List<QualityReportRow>> qualityReport(
        @RequestParam(required = false) Long supplierId,
        @RequestParam(required = false) String lotNumber,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate
    ) {
        return ApiResponse.success(service.qualityReport(supplierId, lotNumber, fromDate, toDate));
    }

    @GetMapping("/broker-commissions")
    @PreAuthorize("hasAuthority('BROKER_COMMISSION_VIEW')")
    public ApiResponse<List<BrokerCommissionRow>> brokerCommissions(
        @RequestParam(required = false) Long brokerId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate
    ) {
        return ApiResponse.success(service.brokerCommissions(brokerId, fromDate, toDate));
    }

    @PostMapping("/quality-rules")
    @PreAuthorize("hasAuthority('QUALITY_RULE_MANAGE')")
    public ApiResponse<QualityRule> createQualityRule(
        @Valid @RequestBody QualityRuleRequest request
    ) {
        return ApiResponse.success(service.createQualityRule(request));
    }

    @DeleteMapping("/quality-rules/{id}")
    @PreAuthorize("hasAuthority('QUALITY_RULE_MANAGE')")
    public ApiResponse<Void> deactivateQualityRule(@PathVariable long id) {
        service.deactivateQualityRule(id);
        return ApiResponse.success(null);
    }
}
