package com.ayurvedacare.controller;

import com.ayurvedacare.dto.AnalyticsDto;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.AnalyticsService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/merchant/analytics")
public class MerchantAnalyticsController {

    private final AnalyticsService analyticsService;

    public MerchantAnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/metrics")
    public ResponseEntity<AnalyticsDto.MerchantMetricsDto> getMetrics(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        Long businessId = principal.getBusinessId();
        return ResponseEntity.ok(analyticsService.getMerchantMetrics(businessId));
    }

    @GetMapping("/export-csv")
    public ResponseEntity<byte[]> exportOrdersCsv(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        Long businessId = principal.getBusinessId();
        byte[] csvData = analyticsService.generateOrdersCsv(businessId);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"orders-manifest.csv\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvData);
    }
}
