package com.ricemill.operations.production.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.Valid;
import java.util.List;

public record OutputListRequest(@NotNull @Size(min = 1, max = 100) @Valid List<OutputRequest> outputs) {}
