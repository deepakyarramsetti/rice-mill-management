package com.ricemill.security.dto;

import jakarta.validation.constraints.NotNull;
import java.util.Set;

public record UpdatePermissionsRequest(@NotNull Set<String> permissions) {}
