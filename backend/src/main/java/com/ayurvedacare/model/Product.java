package com.ayurvedacare.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "products", indexes = {
    @Index(name = "idx_products_tenant_lookup", columnList = "business_id, is_published, is_archived"),
    @Index(name = "idx_products_category_price", columnList = "business_id, category, price")
})
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "business_id", nullable = false)
    private Long businessId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, length = 100)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "stock_quantity", nullable = false)
    private Integer stockQuantity;

    private String sku;

    @Column(name = "images_json", columnDefinition = "TEXT")
    private String imagesJson; // JSON array of asset URLs

    @Enumerated(EnumType.STRING)
    @Column(name = "classical_form", length = 50)
    private ClassicalForm classicalForm;

    @Column(name = "dosha_suitability", length = 50)
    private String doshaSuitability; // Vata, Pitta, Kapha, Tridoshic

    @Column(name = "botanical_ingredients", columnDefinition = "TEXT")
    private String botanicalIngredients;

    @Column(name = "is_published", nullable = false)
    private boolean published = true;

    @Column(name = "is_archived", nullable = false)
    private boolean archived = false; // Soft-delete flag (Section 6.3)

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public Product() {}

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getBusinessId() { return businessId; }
    public void setBusinessId(Long businessId) { this.businessId = businessId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public Integer getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(Integer stockQuantity) { this.stockQuantity = stockQuantity; }

    public String getSku() { return sku; }
    public void setSku(String sku) { this.sku = sku; }

    public String getImagesJson() { return imagesJson; }
    public void setImagesJson(String imagesJson) { this.imagesJson = imagesJson; }

    public ClassicalForm getClassicalForm() { return classicalForm; }
    public void setClassicalForm(ClassicalForm classicalForm) { this.classicalForm = classicalForm; }

    public String getDoshaSuitability() { return doshaSuitability; }
    public void setDoshaSuitability(String doshaSuitability) { this.doshaSuitability = doshaSuitability; }

    public String getBotanicalIngredients() { return botanicalIngredients; }
    public void setBotanicalIngredients(String botanicalIngredients) { this.botanicalIngredients = botanicalIngredients; }

    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }

    public boolean isArchived() { return archived; }
    public void setArchived(boolean archived) { this.archived = archived; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
