package com.ricemill.common.persistence.controller;

import com.ricemill.common.persistence.dto.MillSettingsDtos.MillPrintDetails;
import com.ricemill.common.persistence.service.MillSettingsService;
import com.ricemill.common.response.ApiResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/mill-settings")
public class MillPrintDetailsController {
    private final MillSettingsService service;

    public MillPrintDetailsController(MillSettingsService service) {
        this.service = service;
    }

    @GetMapping("/print-details")
    @PreAuthorize("hasAnyAuthority('PURCHASE_VIEW','SALES_VIEW')")
    public ApiResponse<MillPrintDetails> printDetails() {
        return ApiResponse.success(service.printDetails());
    }
}
