package com.ricemill.procurement.cmr.dto;

import java.util.List;

public record Lookups(List<MasterOption> varieties, List<MasterOption> warehouses,
                      List<MasterOption> products, List<MasterOption> machines) {}
