package com.ricemill.security.dto;

import java.util.Set;

public record RoleDto(long id, String code, String name, Set<String> permissions) {}
