package com.ricemill.administration.masters.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.administration.masters.dto.ImportPreview;
import com.ricemill.administration.masters.dto.ImportResult;
import com.ricemill.administration.masters.service.OpeningBalanceImportService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/masters/opening-balances/import")
@PreAuthorize("hasAuthority('OPENING_BALANCE_IMPORT')")
public class OpeningBalanceImportController {
    private final OpeningBalanceImportService service;

    public OpeningBalanceImportController(OpeningBalanceImportService service) {
        this.service = service;
    }

    @PostMapping("/preview")
    public ApiResponse<ImportPreview> preview(@RequestPart("file") MultipartFile file) {
        return ApiResponse.success(service.preview(file));
    }

    @PostMapping("/{batchId}/commit")
    public ApiResponse<ImportResult> commit(@PathVariable long batchId) {
        return ApiResponse.success(service.commit(batchId));
    }
}
