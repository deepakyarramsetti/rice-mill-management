package com.ricemill.security.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.security.dto.PermissionDto;
import com.ricemill.security.dto.RoleDto;
import com.ricemill.security.dto.UpdatePermissionsRequest;
import com.ricemill.security.service.RoleAdministrationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class RoleAdministrationController {
    private final RoleAdministrationService service;

    public RoleAdministrationController(RoleAdministrationService service) {
        this.service = service;
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleDto>> roles() {
        return ApiResponse.success(service.listRoles());
    }

    @GetMapping("/permissions")
    public ApiResponse<List<PermissionDto>> permissions() {
        return ApiResponse.success(service.listPermissions());
    }

    @PutMapping("/roles/{roleCode}/permissions")
    public ApiResponse<RoleDto> updatePermissions(
        @PathVariable String roleCode, @Valid @RequestBody UpdatePermissionsRequest request
    ) {
        return ApiResponse.success(service.replaceRolePermissions(roleCode, request.permissions()));
    }

}
