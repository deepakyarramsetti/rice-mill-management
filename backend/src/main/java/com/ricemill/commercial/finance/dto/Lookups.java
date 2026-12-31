package com.ricemill.commercial.finance.dto;

import java.util.List;

public record Lookups(List<MasterOption> suppliers, List<MasterOption> brokers, List<MasterOption> customers,
                      List<String> paymentModes, List<String> expenseCategories, List<BatchOption> inProgressBatches) {}
