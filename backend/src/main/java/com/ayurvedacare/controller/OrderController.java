package com.ayurvedacare.controller;

import com.ayurvedacare.dto.CheckoutDto;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.OrderService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @PostMapping("/checkout")
    public ResponseEntity<CheckoutDto.OrderResponseDto> checkout(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody CheckoutDto.CheckoutRequest request
    ) {
        CheckoutDto.OrderResponseDto response = orderService.executeCheckout(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/my")
    public ResponseEntity<List<CheckoutDto.OrderResponseDto>> getMyOrders(
            @AuthenticationPrincipal CustomUserPrincipal principal
    ) {
        return ResponseEntity.ok(orderService.getCustomerOrders(principal.getId()));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<CheckoutDto.OrderResponseDto> getOrderDetails(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String orderNumber
    ) {
        return ResponseEntity.ok(orderService.getOrderByNumberForCustomer(principal.getId(), orderNumber));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<CheckoutDto.OrderResponseDto> cancelOrder(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable String orderNumber
    ) {
        return ResponseEntity.ok(orderService.cancelOrder(principal.getId(), orderNumber, false));
    }
}
