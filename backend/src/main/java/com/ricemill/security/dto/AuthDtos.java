package com.ricemill.security.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    public record AuthResponse(String accessToken, long expiresInSeconds, String displayName, Set<String> permissions,
                               boolean passwordChangeRequired) {}

    public record CurrentUserResponse(String username, String displayName, Set<String> permissions,
                                      boolean passwordChangeRequired) {}

    public record ChangePasswordRequest(@NotBlank String currentPassword, @NotBlank String newPassword) {}
}
