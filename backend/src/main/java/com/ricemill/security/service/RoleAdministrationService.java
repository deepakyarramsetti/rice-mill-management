package com.ricemill.security.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ricemill.security.dto.PermissionDto;
import com.ricemill.security.dto.RoleDto;
import com.ricemill.security.entity.PermissionEntity;
import com.ricemill.security.entity.RoleEntity;
import com.ricemill.security.entity.SecurityAuditLogEntity;
import com.ricemill.security.repository.PermissionJpaRepository;
import com.ricemill.security.repository.RoleJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RoleAdministrationService {
    private final RoleJpaRepository roles;
    private final PermissionJpaRepository permissionsRepository;
    private final UserJpaRepository users;
    private final SecurityAuditLogJpaRepository auditLogs;
    private final ObjectMapper objectMapper;
    private final long singleMillId;

    public RoleAdministrationService(RoleJpaRepository roles, PermissionJpaRepository permissionsRepository,
                                     UserJpaRepository users, SecurityAuditLogJpaRepository auditLogs, ObjectMapper objectMapper,
                                     @Value("${ricemill.single-mill-id:1}") long singleMillId) {
        this.roles = roles;
        this.permissionsRepository = permissionsRepository;
        this.users = users;
        this.auditLogs = auditLogs;
        this.objectMapper = objectMapper;
        this.singleMillId = singleMillId;
    }

    public List<RoleDto> listRoles() {
        return roles.findAllByOrderByNameAsc().stream()
            .map(role -> roleDto(role, role.getPermissions().stream().map(PermissionEntity::getCode)
                .collect(java.util.stream.Collectors.toUnmodifiableSet())))
            .toList();
    }

    public List<PermissionDto> listPermissions() {
        return permissionsRepository.findAllByOrderByCodeAsc().stream()
            .map(permission -> new PermissionDto(permission.getCode(), permission.getDescription()))
            .toList();
    }

    @Transactional
    public RoleDto replaceRolePermissions(String roleCode, Set<String> requestedPermissions) {
        RoleEntity role = roles.findByCode(roleCode)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Role not found."));
        Set<String> permissions = new TreeSet<>(requestedPermissions);
        if ("ADMIN".equals(roleCode) && !permissions.contains("USER_MANAGE")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The Admin role must retain user and role management access.");
        }
        Set<String> known = Set.copyOf(permissionsRepository.findAllCodes());
        if (!known.containsAll(permissions)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more permission codes are unknown.");
        }
        String actorName = SecurityContextHolder.getContext().getAuthentication().getName();
        Long actorId = users.findIdByUsername(actorName)
            .orElseThrow(() -> new org.springframework.dao.EmptyResultDataAccessException(1));
        Set<String> previous = role.getPermissions().stream().map(PermissionEntity::getCode)
            .collect(java.util.stream.Collectors.toUnmodifiableSet());
        role.setPermissions(new java.util.HashSet<>(permissionsRepository.findAllByCodeIn(permissions)));
        roles.save(role);
        try {
            auditLogs.save(new SecurityAuditLogEntity(singleMillId, actorId,
                "ROLE_PERMISSIONS_CHANGED", "role", roleCode, permissionSnapshot(previous),
                permissionSnapshot(permissions), null));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize role permission audit data.", exception);
        }
        return roleDto(role, permissions);
    }

    private static RoleDto roleDto(RoleEntity role, Set<String> permissions) {
        return new RoleDto(role.getId(), role.getCode(), role.getName(), permissions);
    }

    private String permissionSnapshot(Set<String> permissions) throws JsonProcessingException {
        return objectMapper.writeValueAsString(java.util.Map.of("permissions", new TreeSet<>(permissions)));
    }
}
