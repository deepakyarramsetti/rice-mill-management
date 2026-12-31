package com.ricemill.security.entity;

import java.time.Instant;

public record User(long id, String username, String passwordHash, String displayName, boolean active,
                    int failedAttempts, Instant lockedUntil, boolean mustChangePassword) {}
