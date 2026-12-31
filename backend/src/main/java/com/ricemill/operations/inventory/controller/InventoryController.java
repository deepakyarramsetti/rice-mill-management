package com.ricemill.operations.inventory.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.operations.inventory.dto.AdjustmentRequest;
import com.ricemill.operations.inventory.dto.InventoryLookups;
import com.ricemill.operations.inventory.dto.LedgerRow;
import com.ricemill.operations.inventory.dto.MovementResult;
import com.ricemill.operations.inventory.dto.ReconciliationRow;
import com.ricemill.operations.inventory.dto.StockRow;
import com.ricemill.operations.inventory.dto.TransferRequest;
import com.ricemill.operations.inventory.service.InventoryService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.time.LocalDate;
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
@RequestMapping("/api/inventory")
public class InventoryController {
    private final InventoryService service;

    public InventoryController(InventoryService service) {
        this.service = service;
    }

    @GetMapping("/lookups")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<InventoryLookups> lookups() {
        return ApiResponse.success(service.lookups());
    }

    @GetMapping("/balances")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<List<StockRow>> balances(
        @RequestParam(required = false) String inventoryType,
        @RequestParam(required = false) Long warehouseId,
        @RequestParam(defaultValue = "") @Size(max = 100) String search
    ) {
        return ApiResponse.success(service.balances(inventoryType, warehouseId, search));
    }

    @GetMapping("/ledger")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<List<LedgerRow>> ledger(
        @RequestParam(required = false) String inventoryType,
        @RequestParam(required = false) Long itemId,
        @RequestParam(required = false) Long lotId,
        @RequestParam(required = false) Long warehouseId,
        @RequestParam(required = false) LocalDate fromDate,
        @RequestParam(required = false) LocalDate toDate,
        @RequestParam(defaultValue = "500") @Min(1) @Max(1000) int limit
    ) {
        return ApiResponse.success(service.ledger(inventoryType, itemId, lotId, warehouseId, fromDate, toDate, limit));
    }

    @GetMapping("/reconciliation")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<List<ReconciliationRow>> reconciliation(
        @RequestParam(required = false) String inventoryType,
        @RequestParam(required = false) Long warehouseId
    ) {
        return ApiResponse.success(service.reconciliation(inventoryType, warehouseId));
    }

    @PostMapping("/transfers")
    @PreAuthorize("hasAuthority('STOCK_TRANSFER')")
    public ApiResponse<MovementResult> transfer(
        @Valid @RequestBody TransferRequest request
    ) {
        return ApiResponse.success(service.transfer(request));
    }

    @PostMapping("/adjustments")
    @PreAuthorize("hasAuthority('STOCK_ADJUST')")
    public ApiResponse<MovementResult> adjust(
        @Valid @RequestBody AdjustmentRequest request
    ) {
        return ApiResponse.success(service.adjust(request));
    }

}
