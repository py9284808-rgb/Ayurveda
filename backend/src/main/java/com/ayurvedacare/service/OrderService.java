package com.ayurvedacare.service;

import com.ayurvedacare.dto.CheckoutDto;
import com.ayurvedacare.exception.InsufficientInventoryException;
import com.ayurvedacare.exception.MultiTenantViolationException;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.*;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.repository.OrderItemRepository;
import com.ayurvedacare.repository.OrderRepository;
import com.ayurvedacare.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final BusinessRepository businessRepository;

    private static final AtomicLong SEQUENCE_COUNTER = new AtomicLong(1001);

    public OrderService(OrderRepository orderRepository,
                        OrderItemRepository orderItemRepository,
                        ProductRepository productRepository,
                        BusinessRepository businessRepository) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.productRepository = productRepository;
        this.businessRepository = businessRepository;
    }

    /**
     * Executes atomic transactional checkout with strict concurrency reservation
     * Conforms to FR-16, FR-17, FR-18, FR-19, FR-20, and Section 3.4
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public CheckoutDto.OrderResponseDto executeCheckout(Long customerId, CheckoutDto.CheckoutRequest request) {
        Long targetBusinessId = request.getBusinessId();
        Business business = businessRepository.findById(targetBusinessId)
                .orElseThrow(() -> new ResourceNotFoundException("Target business not found: " + targetBusinessId));

        if (business.getStoreStatus() == StoreStatus.SUSPENDED) {
            throw new IllegalArgumentException("This merchant storefront is currently suspended and cannot accept orders");
        }

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cart cannot be empty for checkout");
        }

        // 1. Single-Merchant Cart Guard (FR-16)
        // Verify all items in cart strictly belong to the same merchant/tenant
        List<Product> products = new ArrayList<>();
        BigDecimal computedTotal = BigDecimal.ZERO;

        for (CheckoutDto.CheckoutItemDto itemDto : request.getItems()) {
            Product product = productRepository.findByIdAndArchivedFalse(itemDto.getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + itemDto.getProductId()));

            if (!product.getBusinessId().equals(targetBusinessId)) {
                throw new MultiTenantViolationException(
                        String.format("Single-Merchant Cart Violation: Product '%s' belongs to a different merchant.", product.getName())
                );
            }

            if (!product.isPublished()) {
                throw new IllegalArgumentException("Product '" + product.getName() + "' is not currently available for sale");
            }

            products.add(product);
            computedTotal = computedTotal.add(product.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity())));
        }

        // 2. Atomic Stock Decrement & Concurrency Locking (FR-19 & Section 3.4)
        // Condition: stockQuantity >= quantity; if updated count == 0, abort transaction immediately!
        for (int i = 0; i < request.getItems().size(); i++) {
            CheckoutDto.CheckoutItemDto itemDto = request.getItems().get(i);
            Product product = products.get(i);

            int updated = productRepository.decrementStockAtomic(product.getId(), targetBusinessId, itemDto.getQuantity());
            if (updated == 0) {
                // Stock exhausted or concurrent race condition detected
                // Triggers immediate transaction rollback and HTTP 409 Conflict
                throw new InsufficientInventoryException(
                        product.getId(),
                        product.getName(),
                        itemDto.getQuantity(),
                        product.getStockQuantity()
                );
            }
        }

        // 3. Unique Sequential Order Tracking Number (FR-20)
        String orderNumber = generateUniqueOrderNumber();

        // 4. Order Document Creation & Price / Metadata Freezing (FR-17, FR-18)
        Order order = new Order();
        order.setOrderNumber(orderNumber);
        order.setCustomerId(customerId);
        order.setBusinessId(targetBusinessId);
        order.setShippingName(request.getShippingName());
        order.setShippingAddress(request.getShippingAddress());
        order.setShippingPhone(request.getShippingPhone());
        order.setTotalAmount(computedTotal);
        order.setPaymentStatus("PAID");
        order.setOrderStatus(OrderStatus.PENDING);
        order = orderRepository.save(order);

        List<OrderItem> orderItems = new ArrayList<>();
        for (int i = 0; i < request.getItems().size(); i++) {
            CheckoutDto.CheckoutItemDto itemDto = request.getItems().get(i);
            Product product = products.get(i);

            OrderItem orderItem = new OrderItem(
                    order,
                    product.getId(),
                    product.getName(),      // Frozen Name snapshot
                    product.getPrice(),     // Frozen Price snapshot
                    itemDto.getQuantity()
            );
            orderItems.add(orderItemRepository.save(orderItem));
        }

        order.setItems(orderItems);
        return new CheckoutDto.OrderResponseDto(order);
    }

    private String generateUniqueOrderNumber() {
        String num;
        do {
            num = String.format("ORD-2026-%05d", (System.currentTimeMillis() % 90000) + SEQUENCE_COUNTER.getAndIncrement() % 10000);
        } while (orderRepository.findByOrderNumber(num).isPresent());
        return num;
    }

    // Customer order history & tracking (FR-23)
    public List<CheckoutDto.OrderResponseDto> getCustomerOrders(Long customerId) {
        return orderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId)
                .stream().map(CheckoutDto.OrderResponseDto::new).collect(Collectors.toList());
    }

    public CheckoutDto.OrderResponseDto getOrderByNumberForCustomer(Long customerId, String orderNumber) {
        Order order = orderRepository.findByOrderNumberAndCustomerId(orderNumber, customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));
        return new CheckoutDto.OrderResponseDto(order);
    }

    // Merchant order fulfillment management (FR-21, FR-34)
    public List<CheckoutDto.OrderResponseDto> getMerchantOrders(Long businessId, OrderStatus status, String keyword) {
        return orderRepository.searchMerchantOrders(businessId, status, keyword)
                .stream().map(CheckoutDto.OrderResponseDto::new).collect(Collectors.toList());
    }

    @Transactional
    public CheckoutDto.OrderResponseDto updateOrderStatus(Long businessId, String orderNumber, OrderStatus nextStatus) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        // Tenancy check
        if (!order.getBusinessId().equals(businessId)) {
            throw new MultiTenantViolationException("Unauthorized: Order belongs to another merchant");
        }

        // Validate lifecycle transition: PENDING -> CONFIRMED -> PROCESSING -> SHIPPED -> DELIVERED -> CANCELLED
        OrderStatus current = order.getOrderStatus();
        if (current == OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Delivered orders cannot be modified");
        }
        if (current == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Cancelled orders cannot be altered");
        }

        order.setOrderStatus(nextStatus);
        order = orderRepository.save(order);
        return new CheckoutDto.OrderResponseDto(order);
    }

    // Order cancellation & atomic restock (FR-22)
    @Transactional
    public CheckoutDto.OrderResponseDto cancelOrder(Long customerOrMerchantId, String orderNumber, boolean isMerchant) {
        Order order = orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderNumber));

        if (!isMerchant && !order.getCustomerId().equals(customerOrMerchantId)) {
            throw new MultiTenantViolationException("Unauthorized: Cannot cancel another customer's order");
        }
        if (isMerchant && !order.getBusinessId().equals(customerOrMerchantId)) {
            throw new MultiTenantViolationException("Unauthorized: Cannot cancel another merchant's order");
        }

        if (order.getOrderStatus() == OrderStatus.SHIPPED || order.getOrderStatus() == OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Cannot cancel order that has already been dispatched or delivered");
        }

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            throw new IllegalArgumentException("Order is already cancelled");
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        order = orderRepository.save(order);

        // Atomic inventory restock (FR-22)
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                productRepository.restockAtomic(item.getProductId(), item.getQuantity());
            }
        }

        return new CheckoutDto.OrderResponseDto(order);
    }
}
