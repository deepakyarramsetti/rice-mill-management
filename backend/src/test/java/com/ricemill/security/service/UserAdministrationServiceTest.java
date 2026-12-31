package com.ricemill.security.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ricemill.security.dto.UserAdministrationDtos.ResetPasswordResponse;
import com.ricemill.security.dto.UserAdministrationDtos.UpdateUserRequest;
import com.ricemill.security.entity.RoleEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.repository.RefreshTokenJpaRepository;
import com.ricemill.security.repository.RoleJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.security.repository.UserRoleJpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class UserAdministrationServiceTest {
    private final UserJpaRepository users = mock(UserJpaRepository.class);
    private final UserRoleJpaRepository userRoles = mock(UserRoleJpaRepository.class);
    private final RoleJpaRepository roles = mock(RoleJpaRepository.class);
    private final RefreshTokenJpaRepository refreshTokens = mock(RefreshTokenJpaRepository.class);
    private final SecurityAuditLogJpaRepository auditLogs = mock(SecurityAuditLogJpaRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final UserAdministrationService service = new UserAdministrationService(
        users, userRoles, roles, refreshTokens, auditLogs, passwordEncoder, new ObjectMapper(), 1
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void administratorCannotDeactivateSelf() {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("admin", null, List.of()));
        UserEntity target = mock(UserEntity.class);
        when(target.getId()).thenReturn(7L);
        when(target.getUsername()).thenReturn("admin");
        when(target.isActive()).thenReturn(true);
        when(users.findByIdForUpdate(7L)).thenReturn(Optional.of(target));

        assertThrows(ResponseStatusException.class, () -> service.deactivateUser(7L));
    }

    @Test
    void lastActiveAdministratorCannotBeDeactivated() {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("owner", null, List.of()));
        UserEntity target = mock(UserEntity.class);
        when(target.getId()).thenReturn(8L);
        when(target.getUsername()).thenReturn("admin");
        when(target.isActive()).thenReturn(true);
        when(users.findByIdForUpdate(8L)).thenReturn(Optional.of(target));
        when(userRoles.findRoleCodesByUserId(8L)).thenReturn(List.of("ADMIN"));
        when(userRoles.countActiveAdmins()).thenReturn(1L);

        assertThrows(ResponseStatusException.class, () -> service.deactivateUser(8L));
    }

    @Test
    void passwordResetMarksChangeRequiredAndRevokesRefreshTokens() {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("owner", null, List.of()));
        UserEntity target = mock(UserEntity.class);
        when(target.getId()).thenReturn(9L);
        when(target.getUsername()).thenReturn("operator");
        when(target.isActive()).thenReturn(true);
        when(users.findByIdForUpdate(9L)).thenReturn(Optional.of(target));
        when(users.findIdByUsername("owner")).thenReturn(Optional.of(1L));
        when(passwordEncoder.encode(any(String.class))).thenReturn("encoded");

        ResetPasswordResponse response = service.resetPassword(9L);

        verify(target).setMustChangePassword(true);
        verify(target).setPasswordHash(eq("encoded"));
        verify(refreshTokens).revokeAllByUserId(eq(9L), any(Instant.class));
        verify(auditLogs).save(any());
        org.junit.jupiter.api.Assertions.assertTrue(response.passwordChangeRequired());
    }

    @Test
    void administratorCanReactivateUser() {
        SecurityContextHolder.getContext().setAuthentication(
            new UsernamePasswordAuthenticationToken("owner", null, List.of()));
        UserEntity target = mock(UserEntity.class);
        when(target.getId()).thenReturn(10L);
        when(target.getUsername()).thenReturn("operator");
        when(target.getDisplayName()).thenReturn("Old Name");
        when(target.isActive()).thenReturn(false);
        org.mockito.Mockito.doAnswer(invocation -> {
            when(target.isActive()).thenReturn(invocation.getArgument(0));
            return null;
        }).when(target).setActive(any(Boolean.class));
        when(users.findByIdForUpdate(10L)).thenReturn(Optional.of(target));
        when(users.existsByUsername("operator")).thenReturn(false);
        when(userRoles.findRoleCodesByUserId(10L)).thenReturn(List.of("SALES_USER"));
        RoleEntity salesRole = role("SALES_USER");
        when(roles.findAllByCodeIn(Set.of("SALES_USER"))).thenReturn(Set.of(salesRole));
        when(users.findIdByUsername("owner")).thenReturn(Optional.of(1L));

        var response = service.updateUser(10L, new UpdateUserRequest(
            "operator", "Operator", true, Set.of("SALES_USER")));

        verify(target).setActive(true);
        verify(refreshTokens, org.mockito.Mockito.never()).revokeAllByUserId(
            eq(10L), any(Instant.class));
        org.junit.jupiter.api.Assertions.assertTrue(response.active());
    }

    private static RoleEntity role(String code) {
        RoleEntity role = mock(RoleEntity.class);
        when(role.getId()).thenReturn(1L);
        when(role.getCode()).thenReturn(code);
        return role;
    }
}
