package com.ricemill.security.dto;

public record AuthSession(AuthDtos.AuthResponse response, String refreshToken) {}
