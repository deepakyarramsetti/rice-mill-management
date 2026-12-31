package com.ricemill.security.service;

import com.ricemill.config.JwtProperties;
import com.ricemill.security.dto.AuthDtos;
import com.ricemill.security.dto.AuthSession;
import com.ricemill.security.entity.LoginHistoryEntity;
import com.ricemill.security.entity.RefreshTokenEntity;
import com.ricemill.security.entity.SecurityAuditLogEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.jwt.JwtTokenService;
import com.ricemill.security.repository.LoginHistoryJpaRepository;
import com.ricemill.security.repository.RefreshTokenJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.security.repository.UserRoleJpaRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private static final int MAX_FAILED_ATTEMPTS = 5;
    private static final int LOCK_MINUTES = 15;
    private final UserJpaRepository users;
    private final UserRoleJpaRepository userRoles;
    private final RefreshTokenJpaRepository refreshTokens;
    private final LoginHistoryJpaRepository loginHistory;
    private final SecurityAuditLogJpaRepository auditLogs;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties properties;
    private final TransactionTemplate transaction;
    private final long singleMillId;
    private final SecureRandom secureRandom = new SecureRandom();

    public AuthService(
        UserJpaRepository users,
        UserRoleJpaRepository userRoles,
        RefreshTokenJpaRepository refreshTokens,
        LoginHistoryJpaRepository loginHistory,
        SecurityAuditLogJpaRepository auditLogs,
        PasswordEncoder passwordEncoder,
        JwtTokenService jwtTokenService,
        JwtProperties properties,
        PlatformTransactionManager transactionManager,
        @Value("${ricemill.single-mill-id:1}") long singleMillId
    ) {
        this.users = users;
        this.userRoles = userRoles;
        this.refreshTokens = refreshTokens;
        this.loginHistory = loginHistory;
        this.auditLogs = auditLogs;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.singleMillId = singleMillId;
    }

    public AuthSession login(String username, String password, String remoteAddress) {
        UserEntity user = users.findByUsername(username).orElse(null);
        if (user == null) {
            recordLogin(null, username, false, remoteAddress);
            throw unauthorized();
        }

        Instant now = Instant.now();
        if (!user.isActive() || (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now))) {
            recordLogin(user, username, false, remoteAddress);
            throw unauthorized();
        }
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            users.recordFailedLogin(user.getId(), MAX_FAILED_ATTEMPTS - 1, now.plusSeconds(LOCK_MINUTES * 60L));
            recordLogin(user, username, false, remoteAddress);
            throw unauthorized();
        }

        return transaction.execute(status -> {
            users.clearFailedLogins(user.getId());
            Set<String> permissions = permissionsFor(user.getId());
            String refreshToken = createRefreshToken(user);
            recordLogin(user, username, true, remoteAddress);
            return new AuthSession(
                new AuthDtos.AuthResponse(jwtTokenService.issue(username, permissions, user.isMustChangePassword()),
                    jwtTokenService.expiresInSeconds(), user.getDisplayName(), permissions, user.isMustChangePassword()),
                refreshToken);
        });
    }

    public AuthSession refresh(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw unauthorized();
        }
        String oldHash = hash(rawToken);
        return transaction.execute(status -> {
            RefreshTokenEntity oldToken = refreshTokens.findByTokenHashForUpdate(oldHash).orElse(null);
            Instant now = Instant.now();
            if (oldToken == null || oldToken.getRevokedAt() != null || !oldToken.getExpiresAt().isAfter(now)) {
                throw unauthorized();
            }
            oldToken.setRevokedAt(now);
            UserEntity user = oldToken.getUser();
            if (!user.isActive()) {
                throw unauthorized();
            }
            Set<String> permissions = permissionsFor(user.getId());
            String replacement = createRefreshToken(user);
            oldToken.setReplacedByHash(hash(replacement));
            return new AuthSession(new AuthDtos.AuthResponse(jwtTokenService.issue(user.getUsername(), permissions,
                user.isMustChangePassword()), jwtTokenService.expiresInSeconds(), user.getDisplayName(),
                permissions, user.isMustChangePassword()), replacement);
        });
    }

    @Transactional
    public void logout(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            refreshTokens.revokeByTokenHash(hash(rawToken), Instant.now());
        }
    }

    public AuthDtos.CurrentUserResponse currentUser(String username) {
        UserEntity user = users.findByUsername(username)
            .orElseThrow(() -> new org.springframework.dao.EmptyResultDataAccessException(1));
        return new AuthDtos.CurrentUserResponse(user.getUsername(), user.getDisplayName(),
            permissionsFor(user.getId()), user.isMustChangePassword());
    }

    @Transactional
    public AuthSession changePassword(String username, String currentPassword, String newPassword) {
        if (newPassword.length() < 12 || !newPassword.matches("(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{12,}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "New password must be at least 12 characters and include upper-case, lower-case, numeric, and special characters.");
        }
        UserEntity user = users.findByUsernameForUpdate(username)
            .orElseThrow(() -> new org.springframework.dao.EmptyResultDataAccessException(1));
        if (!user.isActive() || !user.isMustChangePassword() ||
            !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw unauthorized();
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a new password different from the current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setMustChangePassword(false);
        auditLogs.save(new SecurityAuditLogEntity(singleMillId, user.getId(), "PASSWORD_CHANGED", "user",
            Long.toString(user.getId()), "{\"passwordChangeRequired\":true}",
            "{\"passwordChangeRequired\":false}", "Forced initial password change"));
        refreshTokens.revokeAllByUserId(user.getId(), Instant.now());
        Set<String> permissions = permissionsFor(user.getId());
        String refreshToken = createRefreshToken(user);
        return new AuthSession(new AuthDtos.AuthResponse(jwtTokenService.issue(username, permissions),
            jwtTokenService.expiresInSeconds(), user.getDisplayName(), permissions, false), refreshToken);
    }

    private Set<String> permissionsFor(long userId) {
        return Set.copyOf(userRoles.findPermissionCodesByUserId(userId));
    }

    private String createRefreshToken(UserEntity user) {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        String token = HexFormat.of().formatHex(bytes);
        refreshTokens.save(new RefreshTokenEntity(user, hash(token),
            Instant.now().plusSeconds(properties.refreshDays() * 86400)));
        return token;
    }

    private void recordLogin(UserEntity user, String username, boolean succeeded, String remoteAddress) {
        loginHistory.save(new LoginHistoryEntity(user, username, succeeded, remoteAddress));
    }

    private String hash(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is required by the runtime.", exception);
        }
    }

    private ResponseStatusException unauthorized() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid username, password, or session.");
    }
}
