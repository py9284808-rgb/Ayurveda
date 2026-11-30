package com.ayurvedacare.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    @JsonIgnore
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "frozen_product_name", nullable = false, length = 255)
    private String frozenProductName;

    @Column(name = "frozen_unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal frozenUnitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal subtotal;

    public OrderItem() {}

    public OrderItem(Order order, Long productId, String frozenProductName, BigDecimal frozenUnitPrice, Integer quantity) {
        this.order = order;
        this.productId = productId;
        this.frozenProductName = frozenProductName;
        this.frozenUnitPrice = frozenUnitPrice;
        this.quantity = quantity;
        this.subtotal = frozenUnitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }

    public Long getProductId() { return productId; }
    public void setProductId(Long productId) { this.productId = productId; }

    public String getFrozenProductName() { return frozenProductName; }
    public void setFrozenProductName(String frozenProductName) { this.frozenProductName = frozenProductName; }

    public BigDecimal getFrozenUnitPrice() { return frozenUnitPrice; }
    public void setFrozenUnitPrice(BigDecimal frozenUnitPrice) { this.frozenUnitPrice = frozenUnitPrice; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    public BigDecimal getSubtotal() { return subtotal; }
    public void setSubtotal(BigDecimal subtotal) { this.subtotal = subtotal; }
}
