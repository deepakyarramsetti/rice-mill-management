package com.ricemill.reporting.dashboard.controller;

import com.ricemill.common.response.ApiResponse;
import com.ricemill.reporting.dashboard.dto.DashboardOverview;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final ZoneId businessZone;

    public DashboardController(@Value("${ricemill.timezone:Asia/Kolkata}") String timezone) {
        this.businessZone = ZoneId.of(timezone);
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAuthority('DASHBOARD_VIEW')")
    public ApiResponse<DashboardOverview> overview() {
        return ApiResponse.success(new DashboardOverview(LocalDate.now(businessZone), businessZone.getId(), "Foundation",
            List.of("Authentication", "Role-based access", "Document numbering", "Period locks")));
    }

}
