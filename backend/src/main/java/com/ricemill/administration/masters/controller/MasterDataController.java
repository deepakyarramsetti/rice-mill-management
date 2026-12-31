package com.ricemill.administration.masters.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.administration.masters.dto.MasterPage;
import com.ricemill.administration.masters.dto.MasterRecord;
import com.ricemill.administration.masters.dto.MasterRecordRequest;
import com.ricemill.administration.masters.service.MasterDataService;
import jakarta.validation.Valid;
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
@RequestMapping("/api/masters")
public class MasterDataController {
    private final MasterDataService service;

    public MasterDataController(MasterDataService service) {
        this.service = service;
    }

    @GetMapping("/{type}")
    @PreAuthorize("hasAuthority('MASTER_DATA_VIEW')")
    public ApiResponse<MasterPage> list(
        @PathVariable String type,
        @RequestParam(defaultValue = "0") @jakarta.validation.constraints.Min(0) int page,
        @RequestParam(defaultValue = "20") @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(100) int size,
        @RequestParam(defaultValue = "") String search,
        @RequestParam(required = false) Boolean active,
        @RequestParam(required = false) String filterValue
    ) {
        return ApiResponse.success(service.list(type, page, size, search, active, filterValue));
    }

    @GetMapping("/{type}/{id}")
    @PreAuthorize("hasAuthority('MASTER_DATA_VIEW')")
    public ApiResponse<MasterRecord> get(@PathVariable String type, @PathVariable long id) {
        return ApiResponse.success(service.get(type, id));
    }

    @PostMapping("/{type}")
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ApiResponse<MasterRecord> create(
        @PathVariable String type, @Valid @RequestBody MasterRecordRequest request
    ) {
        return ApiResponse.success(service.create(type, request));
    }

    @PutMapping("/{type}/{id}")
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ApiResponse<MasterRecord> update(
        @PathVariable String type, @PathVariable long id, @Valid @RequestBody MasterRecordRequest request
    ) {
        return ApiResponse.success(service.update(type, id, request));
    }

    @DeleteMapping("/{type}/{id}")
    @PreAuthorize("hasAuthority('MASTER_DATA_MANAGE')")
    public ApiResponse<Void> delete(@PathVariable String type, @PathVariable long id) {
        service.softDelete(type, id);
        return ApiResponse.success(null);
    }

}
