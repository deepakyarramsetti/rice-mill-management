package com.ricemill.commercial.sales.dto;

import java.util.List;

public record Lookups(List<MasterOption> customers, List<ProductOption> products,
                      List<MasterOption> warehouses, List<MasterOption> grades, String millStateCode) {}
