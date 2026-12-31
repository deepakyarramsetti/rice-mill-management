package com.ricemill.procurement.purchase.dto;

import java.util.List;

public record PurchaseLookups(List<MasterLookup> suppliers, List<MasterLookup> brokers,
                              List<MasterLookup> varieties, List<MasterLookup> grades,
                              List<MasterLookup> paddyWarehouses, List<MasterLookup> charges) {}
