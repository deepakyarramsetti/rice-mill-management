package com.ricemill.operations.production.dto;

import java.util.List;

public record Lookups(List<LotOption> paddyLots, List<MasterOption> warehouses, List<MasterOption> products,
                      List<MasterOption> packaging, List<MasterOption> grades, List<MasterOption> machines,
                      List<PackagingStockOption> packagingStock) {}
