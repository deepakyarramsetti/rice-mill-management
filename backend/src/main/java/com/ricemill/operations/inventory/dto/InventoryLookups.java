package com.ricemill.operations.inventory.dto;

import java.util.List;

public record InventoryLookups(List<MasterOption> warehouses, List<MasterOption> products,
                               List<MasterOption> packaging, List<PaddyOption> paddyLots) {}
