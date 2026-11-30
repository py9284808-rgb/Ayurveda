package com.ayurvedacare.controller;

import com.ayurvedacare.dto.AnalyticsDto;
import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.model.ActivityLog;
import com.ayurvedacare.model.Business;
import com.ayurvedacare.model.StoreStatus;
import com.ayurvedacare.model.User;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.AdminService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/tenants")
    public ResponseEntity<List<Business>> getAllTenants() {
        return ResponseEntity.ok(adminService.getAllTenants());
    }

    @PutMapping("/tenants/{tenantId}/status")
    public ResponseEntity<Business> updateTenantStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            HttpServletRequest request,
            @PathVariable Long tenantId,
            @RequestBody Map<String, String> payload
    ) {
        String statusStr = payload.get("status");
        StoreStatus newStatus = StoreStatus.valueOf(statusStr.toUpperCase());
        String ip = request.getRemoteAddr();
        return ResponseEntity.ok(adminService.updateTenantStatus(tenantId, newStatus, principal.getId(), ip));
    }

    @GetMapping("/moderation/queue")
    public ResponseEntity<List<ProductDto>> getModerationQueue() {
        return ResponseEntity.ok(adminService.getModerationQueue());
    }

    @GetMapping("/telemetry")
    public ResponseEntity<AnalyticsDto.PlatformTelemetryDto> getTelemetry() {
        return ResponseEntity.ok(adminService.getPlatformTelemetry());
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<User> updateUserStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            HttpServletRequest request,
            @PathVariable Long userId,
            @RequestBody Map<String, Boolean> payload
    ) {
        boolean active = payload.getOrDefault("active", true);
        String ip = request.getRemoteAddr();
        return ResponseEntity.ok(adminService.updateUserActiveStatus(userId, active, principal.getId(), ip));
    }

    @GetMapping("/audit-logs")
    public ResponseEntity<List<ActivityLog>> getAuditLogs() {
        return ResponseEntity.ok(adminService.getActivityLogs());
    }
}
