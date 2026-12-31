package com.ricemill.security.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.security.dto.PermissionDto;
import com.ricemill.security.dto.RoleDto;
import com.ricemill.security.dto.UpdatePermissionsRequest;
import com.ricemill.security.dto.UserAdministrationDtos.CreateUserRequest;
import com.ricemill.security.dto.UserAdministrationDtos.ResetPasswordResponse;
import com.ricemill.security.dto.UserAdministrationDtos.UpdateUserRequest;
import com.ricemill.security.dto.UserAdministrationDtos.UserDto;
import com.ricemill.security.service.RoleAdministrationService;
import com.ricemill.security.service.UserAdministrationService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasAuthority('USER_MANAGE')")
public class RoleAdministrationController {
    private final RoleAdministrationService service;
    private final UserAdministrationService userService;

    public RoleAdministrationController(RoleAdministrationService service, UserAdministrationService userService) {
        this.service = service;
        this.userService = userService;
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

    @GetMapping("/users")
    public ApiResponse<List<UserDto>> users() {
        return ApiResponse.success(userService.listUsers());
    }

    @PostMapping("/users")
    public ApiResponse<UserDto> createUser(@Valid @RequestBody CreateUserRequest request) {
        return ApiResponse.success(userService.createUser(request));
    }

    @PutMapping("/users/{id}")
    public ApiResponse<UserDto> updateUser(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request) {
        return ApiResponse.success(userService.updateUser(id, request));
    }

    @PatchMapping("/users/{id}/deactivate")
    public ApiResponse<UserDto> deactivateUser(@PathVariable long id) {
        return ApiResponse.success(userService.deactivateUser(id));
    }

    @PostMapping("/users/{id}/reset-password")
    public ApiResponse<ResetPasswordResponse> resetPassword(@PathVariable long id) {
        return ApiResponse.success(userService.resetPassword(id));
    }

}
