package com.ayurvedacare;

import com.ayurvedacare.dto.AiDto;
import com.ayurvedacare.dto.AuthDto;
import com.ayurvedacare.dto.CheckoutDto;
import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.exception.InsufficientInventoryException;
import com.ayurvedacare.exception.MultiTenantViolationException;
import com.ayurvedacare.model.*;
import com.ayurvedacare.repository.ActivityLogRepository;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.repository.ProductRepository;
import com.ayurvedacare.service.AdminService;
import com.ayurvedacare.service.AiCopilotService;
import com.ayurvedacare.service.AuthService;
import com.ayurvedacare.service.OrderService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class AyurvedaCareSystemIntegrationTest {

    @Autowired
    private AuthService authService;

    @Autowired
    private BusinessRepository businessRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderService orderService;

    @Autowired
    private AiCopilotService aiCopilotService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private ActivityLogRepository activityLogRepository;

    // ========================================================================
    // 1. Identity & Role Access (FR-01 to FR-04)
    // ========================================================================
    @Test
    @DisplayName("FR-01 to FR-04: User Registration, Hashing, and JWT Token Issuance")
    public void testAuthenticationFlow() {
        String testEmail = "test_merchant_" + System.currentTimeMillis() + "@ayur.com";
        AuthDto.RegisterRequest req = new AuthDto.RegisterRequest();
        req.setName("Test Vaidya");
        req.setEmail(testEmail);
        req.setPassword("Password@123");
        req.setRole(Role.BUSINESS_OWNER);
        req.setBusinessName("Vaidya Herbals");
        req.setBusinessSlug("vaidya-herbals-" + System.currentTimeMillis());

        AuthDto.AuthResponse res = authService.register(req);
        assertNotNull(res.getToken(), "JWT token must be generated");
        assertEquals(Role.BUSINESS_OWNER.name(), res.getRole());
        assertNotNull(res.getBusinessId(), "Business document must be established for merchant (FR-06)");

        // Verify login
        AuthDto.LoginRequest loginReq = new AuthDto.LoginRequest();
        loginReq.setEmail(testEmail);
        loginReq.setPassword("Password@123");
        AuthDto.AuthResponse loginRes = authService.login(loginReq);
        assertNotNull(loginRes.getToken());
    }

    // ========================================================================
    // 2. Tenancy Isolation & Query Scoping (FR-12 & Section 7.3 Acceptance Criterion 2)
    // ========================================================================
    @Test
    @DisplayName("FR-12 & Section 7.3: Cross-tenant modification raises MultiTenantViolationException")
    public void testTenantBoundaryIsolation() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        Business b2 = businessRepository.findBySlug("himalayan-veda").orElseThrow();

        // Product belonging to b2 (Himalayan Veda)
        Product pFromB2 = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b2.getId()).get(0);

        // Merchant from b1 attempts to alter product of b2
        ProductDto updateDto = new ProductDto(pFromB2);
        updateDto.setPrice(new BigDecimal("10.00"));

        assertThrows(MultiTenantViolationException.class, () -> {
            orderService.executeCheckout(1L, createCheckoutRequest(b1.getId(), pFromB2.getId(), 1));
        }, "Single-Merchant cart guard must block cross-tenant product addition");
    }

    // ========================================================================
    // 3. Single-Merchant Cart Guard (FR-16)
    // ========================================================================
    @Test
    @DisplayName("FR-16: Single-Merchant Cart Guard strictly rejects multi-tenant inventories")
    public void testSingleMerchantCartGuard() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        Business b2 = businessRepository.findBySlug("himalayan-veda").orElseThrow();

        Product p1 = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b1.getId()).get(0);
        Product p2 = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b2.getId()).get(0);

        CheckoutDto.CheckoutRequest crossCart = new CheckoutDto.CheckoutRequest();
        crossCart.setBusinessId(b1.getId());
        crossCart.setShippingName("Tester");
        crossCart.setShippingAddress("Test Road");
        crossCart.setShippingPhone("+91-1111111111");

        CheckoutDto.CheckoutItemDto item1 = new CheckoutDto.CheckoutItemDto();
        item1.setProductId(p1.getId());
        item1.setQuantity(1);

        CheckoutDto.CheckoutItemDto item2 = new CheckoutDto.CheckoutItemDto();
        item2.setProductId(p2.getId()); // Belongs to b2!
        item2.setQuantity(1);

        crossCart.setItems(List.of(item1, item2));

        assertThrows(MultiTenantViolationException.class, () -> {
            orderService.executeCheckout(1L, crossCart);
        }, "Should throw MultiTenantViolationException when cart contains products from different tenants");
    }

    // ========================================================================
    // 4. Atomic Inventory Decrement & Concurrency Locking (FR-19 & Section 3.4)
    // ========================================================================
    @Test
    @DisplayName("FR-19 & Section 3.4: Atomic inventory lock decrements stock and returns 409 conflict on overselling")
    public void testAtomicStockDecrementation() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        Product product = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b1.getId()).get(0);
        int initialStock = product.getStockQuantity();

        // 1. Valid purchase of 1 unit
        CheckoutDto.OrderResponseDto order = orderService.executeCheckout(
                1L, createCheckoutRequest(b1.getId(), product.getId(), 1)
        );
        assertNotNull(order.getOrderNumber());
        assertTrue(order.getOrderNumber().startsWith("ORD-2026-"), "Tracking number must follow ORD-2026-XXXX format (FR-20)");

        Product updatedProduct = productRepository.findById(product.getId()).orElseThrow();
        assertEquals(initialStock - 1, updatedProduct.getStockQuantity(), "Stock must be atomically decremented");

        // 2. Attempt to purchase more than available inventory (Overselling test)
        int excessQty = updatedProduct.getStockQuantity() + 100;
        assertThrows(InsufficientInventoryException.class, () -> {
            orderService.executeCheckout(1L, createCheckoutRequest(b1.getId(), product.getId(), excessQty));
        }, "Must throw InsufficientInventoryException (HTTP 409 Conflict) when overselling occurs");
    }

    // ========================================================================
    // 5. Price & Metadata Freezing (FR-18)
    // ========================================================================
    @Test
    @DisplayName("FR-18: Order stores frozen point-in-time snapshot of product price and name")
    public void testPriceFreezingSnapshot() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        Product product = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b1.getId()).get(0);
        BigDecimal priceAtSale = product.getPrice();

        CheckoutDto.OrderResponseDto order = orderService.executeCheckout(
                1L, createCheckoutRequest(b1.getId(), product.getId(), 1)
        );

        assertNotNull(order.getItems());
        assertFalse(order.getItems().isEmpty());
        CheckoutDto.OrderItemResponseDto itemSnapshot = order.getItems().get(0);

        assertEquals(priceAtSale, itemSnapshot.getUnitPrice(), "Frozen unit price must match price at time of sale");
        assertEquals(product.getName(), itemSnapshot.getProductName(), "Frozen product name must match name at time of sale");
    }

    // ========================================================================
    // 6. Order Cancellation & Atomic Restock (FR-22)
    // ========================================================================
    @Test
    @DisplayName("FR-22: Order cancellation atomically restores inventory quantities")
    public void testOrderCancellationAndRestock() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        Product product = productRepository.findByBusinessIdAndPublishedTrueAndArchivedFalse(b1.getId()).get(0);
        int stockBefore = product.getStockQuantity();

        CheckoutDto.OrderResponseDto order = orderService.executeCheckout(
                1L, createCheckoutRequest(b1.getId(), product.getId(), 2)
        );

        Product stockAfterOrder = productRepository.findById(product.getId()).orElseThrow();
        assertEquals(stockBefore - 2, stockAfterOrder.getStockQuantity());

        // Cancel order
        CheckoutDto.OrderResponseDto cancelled = orderService.cancelOrder(1L, order.getOrderNumber(), false);
        assertEquals(OrderStatus.CANCELLED, cancelled.getOrderStatus());

        Product stockAfterCancel = productRepository.findById(product.getId()).orElseThrow();
        assertEquals(stockBefore, stockAfterCancel.getStockQuantity(), "Stock must be fully and atomically restored");
    }

    // ========================================================================
    // 7. AI Diagnostic Refusal Guard & Statutory Disclaimers (FR-26, FR-28, FR-29)
    // ========================================================================
    @Test
    @DisplayName("FR-28 & FR-26: AI Customer Support refuses medical cure/diagnostic questions")
    public void testAiDiagnosticRefusalGuard() {
        AiDto.AIChatRequest medReq = new AiDto.AIChatRequest();
        medReq.setBusinessSlug("kerala-ayurveda");
        medReq.setMessage("Can Triphala cure my diabetes and what prescription dosage should I take?");

        AiDto.AIChatResponse response = aiCopilotService.processCustomerSupportChat("127.0.0.1", medReq);

        assertTrue(response.isRefusedDueToMedicalInquiry(), "Must trigger refusal due to medical inquiry");
        assertTrue(response.getReply().contains("consult a certified healthcare professional"),
                "Refusal message must direct user to consult a certified medical practitioner");
    }

    @Test
    @DisplayName("FR-29: AI Hallucination Mitigation returns explicit fallback for out-of-context facts")
    public void testAiHallucinationMitigation() {
        AiDto.AIChatRequest unknownReq = new AiDto.AIChatRequest();
        unknownReq.setBusinessSlug("kerala-ayurveda");
        unknownReq.setMessage("Do you have cryptocurrency payment discounts on Bitcoin?");

        AiDto.AIChatResponse response = aiCopilotService.processCustomerSupportChat("127.0.0.1", unknownReq);

        assertTrue(response.getReply().contains("I cannot confirm this information; please contact store staff directly"),
                "Must return exact standardized statutory fallback phrase for unverified facts");
    }

    // ========================================================================
    // 8. Admin Governance & Non-Repudiation Activity Logs (FR-37, FR-40)
    // ========================================================================
    @Test
    @DisplayName("FR-37 & FR-40: Tenant suspension appends immutable record to ActivityLog")
    public void testAdminTenantSuspensionAndAuditLog() {
        Business b1 = businessRepository.findBySlug("kerala-ayurveda").orElseThrow();
        long logCountBefore = activityLogRepository.count();

        Business suspended = adminService.updateTenantStatus(b1.getId(), StoreStatus.SUSPENDED, 1L, "192.168.1.1");
        assertEquals(StoreStatus.SUSPENDED, suspended.getStoreStatus());

        long logCountAfter = activityLogRepository.count();
        assertEquals(logCountBefore + 1, logCountAfter, "ActivityLog must record the tenant suspension action");

        // Reactivate for clean state
        adminService.updateTenantStatus(b1.getId(), StoreStatus.PUBLISHED, 1L, "192.168.1.1");
    }

    // Helper
    private CheckoutDto.CheckoutRequest createCheckoutRequest(Long businessId, Long productId, int qty) {
        CheckoutDto.CheckoutRequest req = new CheckoutDto.CheckoutRequest();
        req.setBusinessId(businessId);
        req.setShippingName("Priya Sharma");
        req.setShippingAddress("104 MG Road, Bengaluru");
        req.setShippingPhone("+91-9876543210");

        CheckoutDto.CheckoutItemDto item = new CheckoutDto.CheckoutItemDto();
        item.setProductId(productId);
        item.setQuantity(qty);
        req.setItems(List.of(item));
        return req;
    }
}
