package com.ricemill.administration.masters.dto;

import java.time.Instant;
import java.util.Map;

public record MasterRecord(long id, String type, String code, String name, Map<String, Object> details,
                           boolean active, int version, Instant createdAt, Instant updatedAt) {}
