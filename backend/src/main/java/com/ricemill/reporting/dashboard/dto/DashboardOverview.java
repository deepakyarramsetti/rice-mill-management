package com.ricemill.reporting.dashboard.dto;

import java.time.LocalDate;
import java.util.List;

public record DashboardOverview(LocalDate businessDate, String timezone, String phase, List<String> availableModules) {}
