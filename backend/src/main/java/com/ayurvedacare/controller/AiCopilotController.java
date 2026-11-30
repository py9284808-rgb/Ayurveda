package com.ayurvedacare.controller;

import com.ayurvedacare.dto.AiDto;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.AiCopilotService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
public class AiCopilotController {

    private final AiCopilotService aiCopilotService;

    public AiCopilotController(AiCopilotService aiCopilotService) {
        this.aiCopilotService = aiCopilotService;
    }

    @PostMapping("/generate-description")
    public ResponseEntity<AiDto.AIDescriptionResponse> generateDescription(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody AiDto.AIDescriptionRequest request
    ) {
        Long businessId = principal.getBusinessId();
        if (businessId == null) {
            throw new IllegalArgumentException("Authenticated user has no associated business tenant");
        }
        return ResponseEntity.ok(aiCopilotService.generateProductDescription(businessId, principal.getId(), request));
    }

    @PostMapping("/storefront-chat")
    public ResponseEntity<AiDto.AIChatResponse> storefrontChat(
            HttpServletRequest servletRequest,
            @Valid @RequestBody AiDto.AIChatRequest request
    ) {
        String clientIp = servletRequest.getHeader("X-Forwarded-For");
        if (clientIp == null || clientIp.isBlank()) {
            clientIp = servletRequest.getRemoteAddr();
        }
        return ResponseEntity.ok(aiCopilotService.processCustomerSupportChat(clientIp, request));
    }
}
