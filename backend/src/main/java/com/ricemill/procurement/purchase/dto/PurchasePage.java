package com.ricemill.procurement.purchase.dto;

import java.util.List;

public record PurchasePage(List<PurchaseSummary> items, int page, int size, long totalElements, int totalPages) {}
