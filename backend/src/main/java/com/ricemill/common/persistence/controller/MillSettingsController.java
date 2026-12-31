package com.ricemill.common.persistence.controller;

import com.ricemill.common.persistence.dto.MillSettingsDtos.MillSettingsRequest;
import com.ricemill.common.persistence.dto.MillSettingsDtos.MillSettingsResponse;
import com.ricemill.common.persistence.service.MillSettingsService;
import com.ricemill.common.response.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/mill-settings")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class MillSettingsController {
    private final MillSettingsService service;

    public MillSettingsController(MillSettingsService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<MillSettingsResponse> get() {
        return ApiResponse.success(service.get());
    }

    @PutMapping(consumes = "multipart/form-data")
    public ApiResponse<MillSettingsResponse> update(
        @Valid @RequestPart("settings") MillSettingsRequest settings,
        @RequestPart(value = "logo", required = false) MultipartFile logo
    ) {
        return ApiResponse.success(service.update(settings, logo));
    }
}
