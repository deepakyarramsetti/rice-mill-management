package com.ricemill.security.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class UserAdministrationDtos {
    private UserAdministrationDtos() {}

    public record CreateUserRequest(
        @NotBlank @Size(max = 80) String username,
        @NotBlank @Size(max = 160) String displayName,
        @NotBlank @Size(min = 12, max = 100) String password,
        Set<String> roleCodes
    ) {}

    public record UpdateUserRequest(
        @NotBlank @Size(max = 80) String username,
        @NotBlank @Size(max = 160) String displayName,
        boolean active,
        Set<String> roleCodes
    ) {}

    public record UserDto(
        Long id,
        String username,
        String displayName,
        boolean active,
        boolean passwordChangeRequired,
        Set<String> roleCodes
    ) {}

    public record ResetPasswordResponse(
        Long id,
        String username,
        String temporaryPassword,
        boolean passwordChangeRequired
    ) {}
}
