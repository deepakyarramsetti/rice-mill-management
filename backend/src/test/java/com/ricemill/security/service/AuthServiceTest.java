package com.ricemill.security.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.ricemill.config.JwtProperties;
import com.ricemill.security.entity.RefreshTokenEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.jwt.JwtTokenService;
import com.ricemill.security.repository.LoginHistoryJpaRepository;
import com.ricemill.security.repository.RefreshTokenJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.security.repository.UserRoleJpaRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {
    private final UserJpaRepository users = mock(UserJpaRepository.class);
    private final UserRoleJpaRepository userRoles = mock(UserRoleJpaRepository.class);
    private final RefreshTokenJpaRepository refreshTokens = mock(RefreshTokenJpaRepository.class);
    private final LoginHistoryJpaRepository loginHistory = mock(LoginHistoryJpaRepository.class);
    private final SecurityAuditLogJpaRepository auditLogs = mock(SecurityAuditLogJpaRepository.class);
    private final PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
    private final JwtTokenService jwtTokenService = mock(JwtTokenService.class);
    private final PlatformTransactionManager transactionManager = mock(PlatformTransactionManager.class);
    private final AuthService service = new AuthService(users, userRoles, refreshTokens, loginHistory, auditLogs,
        passwordEncoder, jwtTokenService, new JwtProperties("unused", 10, 30), transactionManager, 1);

    @Test
    void incorrectPasswordIncrementsAttemptsAndRecordsFailure() {
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(12L);
        when(user.getUsername()).thenReturn("admin");
        when(user.getPasswordHash()).thenReturn("encoded");
        when(user.getDisplayName()).thenReturn("Administrator");
        when(user.isActive()).thenReturn(true);
        when(user.getLockedUntil()).thenReturn(null);
        when(users.findByUsername("admin")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "encoded")).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> service.login("admin", "wrong", "127.0.0.1"));

        verify(users).recordFailedLogin(eq(user.getId()), eq(4), any(Instant.class));
        verify(loginHistory).save(any());
    }

    @Test
    void refreshRevokesOldTokenAndCreatesReplacement() {
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        UserEntity user = mock(UserEntity.class);
        when(user.getId()).thenReturn(27L);
        when(user.getUsername()).thenReturn("admin");
        when(user.getDisplayName()).thenReturn("Administrator");
        when(user.isActive()).thenReturn(true);
        when(user.isMustChangePassword()).thenReturn(false);
        when(userRoles.findPermissionCodesByUserId(27L)).thenReturn(List.of("MASTER_DATA_VIEW"));
        when(jwtTokenService.issue("admin", java.util.Set.of("MASTER_DATA_VIEW"), false)).thenReturn("access-token");
        when(jwtTokenService.expiresInSeconds()).thenReturn(600L);

        RefreshTokenEntity oldToken = mock(RefreshTokenEntity.class);
        when(oldToken.getRevokedAt()).thenReturn(null);
        when(oldToken.getExpiresAt()).thenReturn(Instant.now().plusSeconds(3600));
        when(oldToken.getUser()).thenReturn(user);
        when(refreshTokens.findByTokenHashForUpdate(anyString())).thenReturn(Optional.of(oldToken));

        var result = service.refresh("original-refresh-token");

        assertNotNull(result.refreshToken());
        assertEquals(96, result.refreshToken().length());
        assertEquals("access-token", result.response().accessToken());
        verify(oldToken).setRevokedAt(any(Instant.class));
        verify(oldToken).setReplacedByHash(anyString());
        verify(refreshTokens).save(any(RefreshTokenEntity.class));
    }
}
