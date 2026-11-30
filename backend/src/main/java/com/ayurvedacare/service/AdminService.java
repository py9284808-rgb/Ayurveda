package com.ayurvedacare.service;

import com.ayurvedacare.dto.AnalyticsDto;
import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.ActivityLog;
import com.ayurvedacare.model.Business;
import com.ayurvedacare.model.Product;
import com.ayurvedacare.model.StoreStatus;
import com.ayurvedacare.model.User;
import com.ayurvedacare.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class AdminService {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final AiUsageLogRepository aiUsageLogRepository;
    private final ActivityLogRepository activityLogRepository;

    private static final Pattern PROHIBITED_CLAIMS_PATTERN = Pattern.compile(
            "\\b(cure|eradicate|guaranteed cure|100% cure|treats cancer|treats diabetes|miracle drug|clinical cure)\\b",
            Pattern.CASE_INSENSITIVE
    );

    public AdminService(BusinessRepository businessRepository,
                        UserRepository userRepository,
                        ProductRepository productRepository,
                        OrderRepository orderRepository,
                        AiUsageLogRepository aiUsageLogRepository,
                        ActivityLogRepository activityLogRepository) {
        this.businessRepository = businessRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.orderRepository = orderRepository;
        this.aiUsageLogRepository = aiUsageLogRepository;
        this.activityLogRepository = activityLogRepository;
    }

    // Central Tenant Directory (FR-36)
    public List<Business> getAllTenants() {
        return businessRepository.findAll();
    }

    // Merchant Status Control & Append-Only Audit Logging (FR-37, FR-40)
    @Transactional
    public Business updateTenantStatus(Long tenantId, StoreStatus newStatus, Long actorId, String ipAddress) {
        Business business = businessRepository.findById(tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Tenant not found: " + tenantId));

        StoreStatus oldStatus = business.getStoreStatus();
        business.setStoreStatus(newStatus);
        business = businessRepository.save(business);

        // Immutable activity log append (FR-40 & Section 3.9)
        String action = newStatus == StoreStatus.SUSPENDED ? "TENANT_SUSPENDED" : "TENANT_ACTIVATED";
        String details = String.format("Status changed from %s to %s for business '%s'", oldStatus, newStatus, business.getName());
        activityLogRepository.save(new ActivityLog(actorId, tenantId, action, "BUSINESS", String.valueOf(tenantId), ipAddress, details));

        return business;
    }

    // User Account Moderation (FR-41, FR-40)
    @Transactional
    public User updateUserActiveStatus(Long userId, boolean active, Long actorId, String ipAddress) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));

        user.setActive(active);
        user = userRepository.save(user);

        String action = active ? "USER_ENABLED" : "ACCOUNT_DISABLED";
        activityLogRepository.save(new ActivityLog(actorId, user.getBusinessId(), action, "USER", String.valueOf(userId), ipAddress, "Account active set to " + active));

        return user;
    }

    // Content Moderation Queue (FR-38)
    public List<ProductDto> getModerationQueue() {
        List<Product> allProducts = productRepository.findAll();
        List<ProductDto> flagged = new ArrayList<>();

        for (Product p : allProducts) {
            if (!p.isArchived()) {
                String fullText = (p.getName() + " " + (p.getDescription() != null ? p.getDescription() : "")).toLowerCase();
                if (PROHIBITED_CLAIMS_PATTERN.matcher(fullText).find()) {
                    flagged.add(new ProductDto(p));
                }
            }
        }
        return flagged;
    }

    // Platform-Wide Telemetry (FR-39)
    public AnalyticsDto.PlatformTelemetryDto getPlatformTelemetry() {
        AnalyticsDto.PlatformTelemetryDto dto = new AnalyticsDto.PlatformTelemetryDto();
        dto.setTotalBusinesses(businessRepository.count());
        dto.setActiveStorefronts(businessRepository.findByStoreStatus(StoreStatus.PUBLISHED).size());
        dto.setTotalOrders(orderRepository.count());
        dto.setTotalUsers(userRepository.count());
        dto.setTotalAiRequests(aiUsageLogRepository.count());
        return dto;
    }

    // Activity Log Retrieval (FR-40)
    public List<ActivityLog> getActivityLogs() {
        return activityLogRepository.findAllByOrderByCreatedAtDesc();
    }
}
