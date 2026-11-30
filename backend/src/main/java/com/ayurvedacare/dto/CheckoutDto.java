package com.ayurvedacare.dto;

import com.ayurvedacare.model.Order;
import com.ayurvedacare.model.OrderItem;
import com.ayurvedacare.model.OrderStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class CheckoutDto {

    public static class CheckoutItemDto {
        @NotNull(message = "Product ID is required")
        private Long productId;

        @NotNull(message = "Quantity is required")
        @Min(value = 1, message = "Quantity must be at least 1")
        private Integer quantity;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }

        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }

    public static class CheckoutRequest {
        @NotNull(message = "Business ID is required (Single-Merchant Cart Guard)")
        private Long businessId;

        @NotBlank(message = "Shipping recipient name is required")
        private String shippingName;

        @NotBlank(message = "Shipping address is required")
        private String shippingAddress;

        @NotBlank(message = "Contact phone number is required")
        private String shippingPhone;

        @NotEmpty(message = "Cart cannot be empty")
        private List<CheckoutItemDto> items;

        public Long getBusinessId() { return businessId; }
        public void setBusinessId(Long businessId) { this.businessId = businessId; }

        public String getShippingName() { return shippingName; }
        public void setShippingName(String shippingName) { this.shippingName = shippingName; }

        public String getShippingAddress() { return shippingAddress; }
        public void setShippingAddress(String shippingAddress) { this.shippingAddress = shippingAddress; }

        public String getShippingPhone() { return shippingPhone; }
        public void setShippingPhone(String shippingPhone) { this.shippingPhone = shippingPhone; }

        public List<CheckoutItemDto> getItems() { return items; }
        public void setItems(List<CheckoutItemDto> items) { this.items = items; }
    }

    public static class OrderItemResponseDto {
        private Long productId;
        private String productName;
        private BigDecimal unitPrice;
        private Integer quantity;
        private BigDecimal subtotal;

        public OrderItemResponseDto(OrderItem item) {
            this.productId = item.getProductId();
            this.productName = item.getFrozenProductName();
            this.unitPrice = item.getFrozenUnitPrice();
            this.quantity = item.getQuantity();
            this.subtotal = item.getSubtotal();
        }

        public Long getProductId() { return productId; }
        public String getProductName() { return productName; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public Integer getQuantity() { return quantity; }
        public BigDecimal getSubtotal() { return subtotal; }
    }

    public static class OrderResponseDto {
        private Long id;
        private String orderNumber;
        private Long customerId;
        private Long businessId;
        private String shippingName;
        private String shippingAddress;
        private String shippingPhone;
        private BigDecimal totalAmount;
        private String paymentStatus;
        private OrderStatus orderStatus;
        private LocalDateTime createdAt;
        private List<OrderItemResponseDto> items;

        public OrderResponseDto(Order order) {
            this.id = order.getId();
            this.orderNumber = order.getOrderNumber();
            this.customerId = order.getCustomerId();
            this.businessId = order.getBusinessId();
            this.shippingName = order.getShippingName();
            this.shippingAddress = order.getShippingAddress();
            this.shippingPhone = order.getShippingPhone();
            this.totalAmount = order.getTotalAmount();
            this.paymentStatus = order.getPaymentStatus();
            this.orderStatus = order.getOrderStatus();
            this.createdAt = order.getCreatedAt();
            if (order.getItems() != null) {
                this.items = order.getItems().stream()
                        .map(OrderItemResponseDto::new)
                        .collect(Collectors.toList());
            }
        }

        public Long getId() { return id; }
        public String getOrderNumber() { return orderNumber; }
        public Long getCustomerId() { return customerId; }
        public Long getBusinessId() { return businessId; }
        public String getShippingName() { return shippingName; }
        public String getShippingAddress() { return shippingAddress; }
        public String getShippingPhone() { return shippingPhone; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public String getPaymentStatus() { return paymentStatus; }
        public OrderStatus getOrderStatus() { return orderStatus; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public List<OrderItemResponseDto> getItems() { return items; }
    }
}
