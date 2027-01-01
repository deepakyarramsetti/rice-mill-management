package com.ricemill.reporting.registers.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.reporting.registers.dto.RegisterFilters;
import com.ricemill.reporting.registers.dto.RegisterPage;
import com.ricemill.reporting.registers.dto.RegisterOptions;
import com.ricemill.reporting.registers.dto.RegisterType;
import com.ricemill.reporting.registers.service.RegistersService;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.security.core.Authentication;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/api/registers")
public class RegistersController {
    private final RegistersService service;

    public RegistersController(RegistersService service) {
        this.service = service;
    }

    @GetMapping("/purchases")
    @PreAuthorize("hasAuthority('PURCHASE_VIEW')")
    public ApiResponse<RegisterPage> purchases(
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long partyId, @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long warehouseId, @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ApiResponse.success(service.page(RegisterType.PURCHASES,
            new RegisterFilters(fromDate, toDate, partyId, productId, warehouseId, page, size)));
    }

    @GetMapping("/sales")
    @PreAuthorize("hasAuthority('SALES_VIEW')")
    public ApiResponse<RegisterPage> sales(
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long partyId, @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long warehouseId, @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ApiResponse.success(service.page(RegisterType.SALES,
            new RegisterFilters(fromDate, toDate, partyId, productId, warehouseId, page, size)));
    }

    @GetMapping("/inward")
    @PreAuthorize("hasAnyAuthority('PURCHASE_VIEW', 'STOCK_VIEW')")
    public ApiResponse<RegisterPage> inward(
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long partyId, @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long warehouseId, @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ApiResponse.success(service.page(RegisterType.INWARD,
            new RegisterFilters(fromDate, toDate, partyId, productId, warehouseId, page, size)));
    }

    @GetMapping("/outward")
    @PreAuthorize("hasAuthority('DISPATCH_VIEW')")
    public ApiResponse<RegisterPage> outward(
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long partyId, @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long warehouseId, @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "50") int size
    ) {
        return ApiResponse.success(service.page(RegisterType.OUTWARD,
            new RegisterFilters(fromDate, toDate, partyId, productId, warehouseId, page, size)));
    }

    @GetMapping("/stock")
    @PreAuthorize("hasAuthority('STOCK_VIEW')")
    public ApiResponse<RegisterPage> stock(
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long productId, @RequestParam(required = false) Long warehouseId,
        @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "50") int size
    ) {
        return ApiResponse.success(service.page(RegisterType.STOCK,
            new RegisterFilters(fromDate, toDate, null, productId, warehouseId, page, size)));
    }

    @GetMapping("/{type}/export.xlsx")
    @PreAuthorize("""
        hasAuthority('PURCHASE_VIEW') or hasAuthority('SALES_VIEW') or
        hasAuthority('STOCK_VIEW') or hasAuthority('DISPATCH_VIEW')
        """)
    public ResponseEntity<byte[]> export(
        @PathVariable String type,
        @RequestParam(required = false) LocalDate fromDate, @RequestParam(required = false) LocalDate toDate,
        @RequestParam(required = false) Long partyId, @RequestParam(required = false) Long productId,
        @RequestParam(required = false) Long warehouseId
    ) {
        RegisterType registerType;
        try {
            registerType = RegisterType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Unknown register type.");
        }
        assertCanView(registerType,
            org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());
        byte[] content = service.export(registerType,
            new RegisterFilters(fromDate, toDate, partyId, productId, warehouseId, 0, 1));
        return ResponseEntity.ok()
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                .filename(registerType.name().toLowerCase(Locale.ROOT) + "-register.xlsx").build().toString())
            .body(content);
    }

    @GetMapping("/{type}/options")
    @PreAuthorize("""
        hasAuthority('PURCHASE_VIEW') or hasAuthority('SALES_VIEW') or
        hasAuthority('STOCK_VIEW') or hasAuthority('DISPATCH_VIEW')
        """)
    public ApiResponse<RegisterOptions> options(@PathVariable String type) {
        RegisterType registerType = parseType(type);
        assertCanView(registerType,
            org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication());
        return ApiResponse.success(service.options(registerType));
    }

    private RegisterType parseType(String type) {
        try {
            return RegisterType.valueOf(type.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Unknown register type.");
        }
    }

    private void assertCanView(RegisterType type, Authentication authentication) {
        String[] requiredPermissions = switch (type) {
            case PURCHASES -> new String[] {"PURCHASE_VIEW"};
            case SALES -> new String[] {"SALES_VIEW"};
            case INWARD -> new String[] {"PURCHASE_VIEW", "STOCK_VIEW"};
            case STOCK -> new String[] {"STOCK_VIEW"};
            case OUTWARD -> new String[] {"DISPATCH_VIEW"};
        };
        if (authentication == null || authentication.getAuthorities().stream()
            .noneMatch(authority -> java.util.Arrays.asList(requiredPermissions).contains(authority.getAuthority()))) {
            throw new org.springframework.security.access.AccessDeniedException("Register access denied.");
        }
    }
}
