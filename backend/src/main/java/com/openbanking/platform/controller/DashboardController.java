package com.openbanking.platform.controller;

import com.openbanking.platform.dto.dashboard.DashboardResponse;
import com.openbanking.platform.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping
    public ResponseEntity<DashboardResponse> getDashboard(@RequestHeader("X-Tenant-Id") UUID tenantId) {
        return ResponseEntity.ok(dashboardService.getDashboardData(tenantId));
    }
}
