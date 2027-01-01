package com.ricemill.reporting.registers.dto;

import java.util.List;

public record RegisterOptions(
    List<RegisterOption> parties,
    List<RegisterOption> products,
    List<RegisterOption> warehouses
) {}
