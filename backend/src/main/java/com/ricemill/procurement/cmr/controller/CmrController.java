package com.ricemill.procurement.cmr.controller;

import com.ricemill.procurement.cmr.dto.AgreementRequest;
import com.ricemill.procurement.cmr.dto.AgreementView;
import com.ricemill.procurement.cmr.dto.ChargeReceipt;
import com.ricemill.procurement.cmr.dto.ChargeReceiptRequest;
import com.ricemill.procurement.cmr.dto.ChargeView;
import com.ricemill.procurement.cmr.dto.CmrBatchRequest;
import com.ricemill.procurement.cmr.dto.DeliveryLineRequest;
import com.ricemill.procurement.cmr.dto.DeliveryRequest;
import com.ricemill.procurement.cmr.dto.DeliveryView;
import com.ricemill.procurement.cmr.dto.EntitlementRequest;
import com.ricemill.procurement.cmr.dto.FeatureStatus;
import com.ricemill.procurement.cmr.dto.Lookups;
import com.ricemill.procurement.cmr.dto.PaddyLot;
import com.ricemill.procurement.cmr.dto.PaddyReceiptRequest;
import com.ricemill.procurement.cmr.dto.ProductStock;
import com.ricemill.procurement.cmr.dto.StockMovement;
import com.ricemill.procurement.cmr.service.CmrService;
import com.ricemill.common.response.ApiResponse;
import com.ricemill.operations.production.dto.BatchDetail;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/cmr")
public class CmrController {
    private final CmrService service;

    public CmrController(CmrService service) {
        this.service = service;
    }

    @GetMapping("/status")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<FeatureStatus> status() {
        return ApiResponse.success(service.status());
    }

    @GetMapping("/lookups")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<Lookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @GetMapping("/agreements")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<AgreementView>> agreements() {
        return ApiResponse.success(service.agreements());
    }

    @PostMapping("/agreements")
    @PreAuthorize("hasAuthority('CMR_MANAGE')")
    public ApiResponse<AgreementView> createAgreement(@Valid @RequestBody AgreementRequest request) {
        return ApiResponse.success(service.createAgreement(new AgreementRequest(
            request.agreementNumber(), request.ownerName(), request.ownerCode(), request.ownerContact(),
            request.targetOtrPercent(), request.millingChargePerQuintal(),
            request.entitlements().stream().map(item -> item == null ? null
                : new EntitlementRequest(item.outputCategory(), item.clientPercent())).toList()
        )));
    }

    @GetMapping("/paddy-stock")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<PaddyLot>> paddyStock(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.paddyStock(agreementId));
    }

    @GetMapping("/paddy-ledger")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<StockMovement>> paddyLedger(
        @RequestParam(required = false) Long agreementId,
        @RequestParam(required = false) Long lotId
    ) {
        return ApiResponse.success(service.paddyLedger(agreementId, lotId));
    }

    @PostMapping("/paddy-receipts")
    @PreAuthorize("hasAuthority('CMR_MANAGE')")
    public ApiResponse<PaddyLot> receivePaddy(@Valid @RequestBody PaddyReceiptRequest request) {
        return ApiResponse.success(service.receivePaddy(new PaddyReceiptRequest(
            request.agreementId(), request.lotNumber(), request.varietyId(), request.warehouseId(),
            request.receivedDate(), request.quantityKg(), request.remarks()
        )));
    }

    @PostMapping("/batches")
    @PreAuthorize("hasAuthority('CMR_MANAGE') and hasAuthority('PRODUCTION_CREATE')")
    public ApiResponse<BatchDetail> createBatch(@Valid @RequestBody CmrBatchRequest request) {
        return ApiResponse.success(service.createBatch(new com.ricemill.operations.production.dto.CmrBatchRequest(
            request.productionDate(), request.cmrPaddyLotId(), request.inputWarehouseId(),
            request.outputWarehouseId(), request.paddyInputKg(), request.productionLine(),
            request.machineId(), request.operatorName(), request.startedAt(), request.remarks()
        )));
    }

    @GetMapping("/product-stock")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<ProductStock>> productStock(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.productStock(agreementId));
    }

    @GetMapping("/product-ledger")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<StockMovement>> productLedger(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.productLedger(agreementId));
    }

    @GetMapping("/deliveries")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<DeliveryView>> deliveries(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.deliveries(agreementId));
    }

    @PostMapping("/deliveries")
    @PreAuthorize("hasAuthority('CMR_DELIVER')")
    public ApiResponse<DeliveryView> deliver(@Valid @RequestBody DeliveryRequest request) {
        return ApiResponse.success(service.deliver(new DeliveryRequest(
            request.agreementId(), request.deliveryDate(), request.receiptReference(), request.remarks(),
            request.lines().stream().map(line -> line == null ? null : new DeliveryLineRequest(
                line.productId(), line.warehouseId(), line.quantityKg())).toList()
        )));
    }

    @GetMapping("/charges")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<ChargeView>> charges(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.charges(agreementId));
    }

    @GetMapping("/charge-receipts")
    @PreAuthorize("hasAuthority('CMR_VIEW')")
    public ApiResponse<List<ChargeReceipt>> chargeReceipts(
        @RequestParam(required = false) Long agreementId
    ) {
        return ApiResponse.success(service.chargeReceipts(agreementId));
    }

    @PostMapping("/charge-receipts")
    @PreAuthorize("hasAuthority('CMR_RECEIVE')")
    public ApiResponse<ChargeReceipt> recordChargeReceipt(
        @Valid @RequestBody ChargeReceiptRequest request
    ) {
        return ApiResponse.success(service.recordChargeReceipt(new ChargeReceiptRequest(
            request.agreementId(), request.receiptDate(), request.amount(),
            request.paymentMode(), request.referenceNumber()
        )));
    }







}
