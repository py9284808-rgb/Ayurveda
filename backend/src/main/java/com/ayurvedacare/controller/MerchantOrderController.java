package com.ayurvedacare.controller;

import com.ayurvedacare.dto.CheckoutDto;
import com.ayurvedacare.model.OrderStatus;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.OrderService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/merchant/orders")
public class MerchantOrderController {

    private final OrderService orderService;

    public MerchantOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @GetMapping
    public ResponseEntity<List<CheckoutDto.OrderResponseDto>> getMerchantOrders(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) String keyword
    ) {
        Long businessId = principal.getBusinessId();
        return ResponseEntity.ok(orderService.getMerchantOrders(businessId, status, keyword));
    }

    @PutMapping("/{orderNumber}/status")
    public ResponseEntity<CheckoutDto.OrderResponseDto> updateOrderStatus(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String orderNumber,
            @RequestBody Map<String, String> payload
    ) {
        Long businessId = principal.getBusinessId();
        String statusStr = payload.get("status");
        if (statusStr == null) {
            throw new IllegalArgumentException("Status attribute is required");
        }
        OrderStatus nextStatus = OrderStatus.valueOf(statusStr.toUpperCase());
        return ResponseEntity.ok(orderService.updateOrderStatus(businessId, orderNumber, nextStatus));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<CheckoutDto.OrderResponseDto> cancelOrder(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String orderNumber
    ) {
        Long businessId = principal.getBusinessId();
        return ResponseEntity.ok(orderService.cancelOrder(businessId, orderNumber, true));
    }
}
