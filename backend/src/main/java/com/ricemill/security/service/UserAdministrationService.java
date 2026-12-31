package com.ricemill.security.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ricemill.security.dto.UserAdministrationDtos.CreateUserRequest;
import com.ricemill.security.dto.UserAdministrationDtos.ResetPasswordResponse;
import com.ricemill.security.dto.UserAdministrationDtos.UpdateUserRequest;
import com.ricemill.security.dto.UserAdministrationDtos.UserDto;
import com.ricemill.security.entity.RoleEntity;
import com.ricemill.security.entity.SecurityAuditLogEntity;
import com.ricemill.security.entity.UserEntity;
import com.ricemill.security.entity.UserRoleEntity;
import com.ricemill.security.repository.RefreshTokenJpaRepository;
import com.ricemill.security.repository.RoleJpaRepository;
import com.ricemill.security.repository.SecurityAuditLogJpaRepository;
import com.ricemill.security.repository.UserJpaRepository;
import com.ricemill.security.repository.UserRoleJpaRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserAdministrationService {
    private final UserJpaRepository users;
    private final UserRoleJpaRepository userRoles;
    private final RoleJpaRepository roles;
    private final RefreshTokenJpaRepository refreshTokens;
    private final SecurityAuditLogJpaRepository auditLogs;
    private final PasswordEncoder passwordEncoder;
    private final ObjectMapper objectMapper;
    private final long singleMillId;
    private final SecureRandom secureRandom = new SecureRandom();

    public UserAdministrationService(UserJpaRepository users, UserRoleJpaRepository userRoles,
                                     RoleJpaRepository roles, RefreshTokenJpaRepository refreshTokens,
                                     SecurityAuditLogJpaRepository auditLogs, PasswordEncoder passwordEncoder,
                                     ObjectMapper objectMapper,
                                     @Value("${ricemill.single-mill-id:1}") long singleMillId) {
        this.users = users;
        this.userRoles = userRoles;
        this.roles = roles;
        this.refreshTokens = refreshTokens;
        this.auditLogs = auditLogs;
        this.passwordEncoder = passwordEncoder;
        this.objectMapper = objectMapper;
        this.singleMillId = singleMillId;
    }

    public List<UserDto> listUsers() {
        return users.findAll().stream()
            .sorted(java.util.Comparator.comparing(UserEntity::getUsername))
            .map(user -> dto(user, Set.copyOf(userRoles.findRoleCodesByUserId(user.getId()))))
            .toList();
    }

    @Transactional
    public UserDto createUser(CreateUserRequest request) {
        String username = request.username().trim();
        if (users.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A user with this username already exists.");
        }
        Set<RoleEntity> assignedRoles = validateAndLoadRoles(request.roleCodes());
        String password = request.password() == null || request.password().isBlank()
            ? generateTemporaryPassword()
            : request.password();
        validatePassword(password);

        UserEntity user = new UserEntity();
        user.setUsername(username);
        user.setDisplayName(request.displayName().trim());
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setActive(true);
        user.setMustChangePassword(true);
        users.save(user);
        replaceRoleAssignments(user.getId(), assignedRoles);
        audit("USER_CREATED", user, null, snapshotRoleEntities(user, assignedRoles, true));
        return dto(user, roleCodes(assignedRoles));
    }

    @Transactional
    public UserDto updateUser(long id, UpdateUserRequest request) {
        UserEntity user = users.findByIdForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        String username = request.username().trim();
        if (!username.equals(user.getUsername()) && users.existsByUsername(username)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A user with this username already exists.");
        }
        Set<RoleEntity> assignedRoles = validateAndLoadRoles(request.roleCodes());
        Set<String> previousRoles = new LinkedHashSet<>(userRoles.findRoleCodesByUserId(id));
        if (request.active() && user.isActive()) {
            // Active status and role assignment are handled below.
        } else if (!request.active()) {
            validateDeactivation(user);
        } else if (previousRoles.contains("ADMIN") && !roleCodes(assignedRoles).contains("ADMIN")) {
            validateRemovingLastAdmin(user, assignedRoles);
        }
        if (previousRoles.contains("ADMIN") && !roleCodes(assignedRoles).contains("ADMIN")) {
            validateRemovingLastAdmin(user, assignedRoles);
        }

        user.setUsername(username);
        user.setDisplayName(request.displayName().trim());
        boolean wasActive = user.isActive();
        user.setActive(request.active());
        replaceRoleAssignments(id, assignedRoles);
        if (wasActive && !request.active()) {
            revokeRefreshTokens(id);
        }
        audit("USER_UPDATED", user, snapshot(user, previousRoles, wasActive),
            snapshotRoleEntities(user, assignedRoles, request.active()));
        return dto(user, roleCodes(assignedRoles));
    }

    @Transactional
    public UserDto deactivateUser(long id) {
        UserEntity user = users.findByIdForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (!user.isActive()) return dto(user, Set.copyOf(userRoles.findRoleCodesByUserId(id)));
        validateDeactivation(user);
        Set<String> previousRoles = new LinkedHashSet<>(userRoles.findRoleCodesByUserId(id));
        user.setActive(false);
        revokeRefreshTokens(id);
        audit("USER_DEACTIVATED", user, snapshot(user, previousRoles, true), snapshot(user, previousRoles, false));
        return dto(user, Set.copyOf(previousRoles));
    }

    @Transactional
    public ResetPasswordResponse resetPassword(long id) {
        UserEntity user = users.findByIdForUpdate(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found."));
        if (!user.isActive()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "An inactive user cannot have its password reset.");
        }
        String temporaryPassword = generateTemporaryPassword();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        revokeRefreshTokens(id);
        audit("USER_PASSWORD_RESET", user, "{\"passwordChangeRequired\":false}", "{\"passwordChangeRequired\":true}");
        return new ResetPasswordResponse(user.getId(), user.getUsername(), temporaryPassword, true);
    }

    private Set<RoleEntity> validateAndLoadRoles(Set<String> roleCodes) {
        Set<String> requested = roleCodes == null ? Set.of() : new TreeSet<>(roleCodes);
        Set<RoleEntity> found = requested.isEmpty() ? Set.of() : roles.findAllByCodeIn(requested);
        Set<String> foundCodes = found.stream().map(RoleEntity::getCode).collect(java.util.stream.Collectors.toSet());
        if (!foundCodes.containsAll(requested)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "One or more role codes are unknown.");
        }
        return found;
    }

    private void replaceRoleAssignments(long userId, Set<RoleEntity> assignedRoles) {
        userRoles.deleteAllByUserId(userId);
        for (RoleEntity role : assignedRoles) {
            userRoles.save(new UserRoleEntity(userId, role.getId()));
        }
    }

    private void validateDeactivation(UserEntity user) {
        String actorName = SecurityContextHolder.getContext().getAuthentication().getName();
        if (user.getUsername().equals(actorName)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot deactivate your own account.");
        }
        Set<String> roleCodes = Set.copyOf(userRoles.findRoleCodesByUserId(user.getId()));
        if (roleCodes.contains("ADMIN") && userRoles.countActiveAdmins() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The last active administrator cannot be deactivated.");
        }
    }

    private void validateRemovingLastAdmin(UserEntity user, Set<RoleEntity> assignedRoles) {
        if (roleCodes(assignedRoles).contains("ADMIN") || !user.isActive()) return;
        if (userRoles.countActiveAdmins() <= 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The last active administrator must retain the ADMIN role.");
        }
    }

    private void revokeRefreshTokens(long userId) {
        refreshTokens.revokeAllByUserId(userId, Instant.now());
    }

    private void validatePassword(String password) {
        if (password.length() < 12 || !password.matches("(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{12,}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Password must be at least 12 characters and include upper-case, lower-case, numeric, and special characters.");
        }
    }

    private String generateTemporaryPassword() {
        byte[] bytes = new byte[12];
        secureRandom.nextBytes(bytes);
        return "Temp-" + java.util.HexFormat.of().formatHex(bytes) + "!";
    }

    private Set<String> roleCodes(Set<RoleEntity> assignedRoles) {
        Set<String> result = new TreeSet<>();
        for (RoleEntity role : assignedRoles) result.add(role.getCode());
        return result;
    }

    private UserDto dto(UserEntity user, Set<String> roleCodes) {
        return new UserDto(user.getId(), user.getUsername(), user.getDisplayName(), user.isActive(),
            user.isMustChangePassword(), roleCodes);
    }

    private void audit(String action, UserEntity user, String previousValues, String newValues) {
        String actorName = SecurityContextHolder.getContext().getAuthentication().getName();
        Long actorId = users.findIdByUsername(actorName).orElse(null);
        auditLogs.save(new SecurityAuditLogEntity(singleMillId, actorId, action, "user",
            Long.toString(user.getId()), previousValues, newValues, null));
    }

    private String snapshot(UserEntity user, Set<?> roleCodes, boolean active) {
        try {
            return objectMapper.writeValueAsString(Map.of(
                "username", user.getUsername(),
                "displayName", user.getDisplayName(),
                "active", active,
                "roleCodes", new TreeSet<>(roleCodes)
            ));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Could not serialize user audit data.", exception);
        }
    }

    private String snapshotRoleEntities(UserEntity user, Set<RoleEntity> roles, boolean active) {
        return snapshot(user, roleCodes(roles), active);
    }
}
