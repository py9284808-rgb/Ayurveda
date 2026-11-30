package com.ayurvedacare.dto;

import com.ayurvedacare.model.ClassicalForm;
import com.ayurvedacare.model.Product;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class ProductDto {

    private Long id;
    private Long businessId;

    @NotBlank(message = "Product name is required")
    private String name;

    private String description;

    @NotBlank(message = "Category is required")
    private String category;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Price must be non-negative")
    private BigDecimal price;

    @NotNull(message = "Stock quantity is required")
    @Min(value = 0, message = "Stock quantity must be non-negative")
    private Integer stockQuantity;

    private String sku;
    private String imagesJson;
    private ClassicalForm classicalForm;
    private String doshaSuitability;
    private String botanicalIngredients;
    private boolean published = true;
    private boolean archived = false;

    public ProductDto() {}

    public ProductDto(Product product) {
        this.id = product.getId();
        this.businessId = product.getBusinessId();
        this.name = product.getName();
        this.description = product.getDescription();
        this.category = product.getCategory();
        this.price = product.getPrice();
        this.stockQuantity = product.getStockQuantity();
        this.sku = product.getSku();
        this.imagesJson = product.getImagesJson();
        this.classicalForm = product.getClassicalForm();
        this.doshaSuitability = product.getDoshaSuitability();
        this.botanicalIngredients = product.getBotanicalIngredients();
        this.published = product.isPublished();
        this.archived = product.isArchived();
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
}
