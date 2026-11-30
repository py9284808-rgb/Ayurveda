package com.ayurvedacare.service;

import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.exception.MultiTenantViolationException;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.ClassicalForm;
import com.ayurvedacare.model.Product;
import com.ayurvedacare.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    // Public storefront catalog search (FR-09, FR-10)
    public List<ProductDto> getStorefrontProducts(Long businessId, String query, String category, String dosha, ClassicalForm form) {
        List<Product> products = productRepository.searchStorefrontProducts(businessId, category, dosha, form, query);
        return products.stream().map(ProductDto::new).collect(Collectors.toList());
    }

    public ProductDto getStorefrontProduct(Long businessId, Long productId) {
        Product product = productRepository.findByIdAndBusinessIdAndArchivedFalse(productId, businessId)
                .filter(Product::isPublished)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found or unavailable in this storefront"));
        return new ProductDto(product);
    }

    // Merchant scoped catalog access (FR-12: Tenant Query Scoping)
    public List<ProductDto> getMerchantProducts(Long businessId) {
        return productRepository.findByBusinessIdAndArchivedFalse(businessId)
                .stream().map(ProductDto::new).collect(Collectors.toList());
    }

    @Transactional
    public ProductDto createProduct(Long businessId, ProductDto dto) {
        validateImageAssets(dto.getImagesJson());

        Product product = new Product();
        product.setBusinessId(businessId);
        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setCategory(dto.getCategory());
        product.setPrice(dto.getPrice());
        product.setStockQuantity(dto.getStockQuantity());
        product.setSku(dto.getSku());
        product.setImagesJson(dto.getImagesJson());
        product.setClassicalForm(dto.getClassicalForm());
        product.setDoshaSuitability(dto.getDoshaSuitability());
        product.setBotanicalIngredients(dto.getBotanicalIngredients());
        product.setPublished(dto.isPublished());
        product.setArchived(false);

        product = productRepository.save(product);
        return new ProductDto(product);
    }

    @Transactional
    public ProductDto updateProduct(Long authenticatedBusinessId, Long productId, ProductDto dto) {
        Product product = productRepository.findByIdAndArchivedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));

        // Strict Tenancy Boundary Guard (FR-12, Section 5.2 & Section 7.3)
        if (!product.getBusinessId().equals(authenticatedBusinessId)) {
            throw new MultiTenantViolationException("Unauthorized: Product belongs to another business tenant");
        }

        validateImageAssets(dto.getImagesJson());

        product.setName(dto.getName());
        product.setDescription(dto.getDescription());
        product.setCategory(dto.getCategory());
        product.setPrice(dto.getPrice());
        product.setStockQuantity(dto.getStockQuantity());
        product.setSku(dto.getSku());
        product.setImagesJson(dto.getImagesJson());
        product.setClassicalForm(dto.getClassicalForm());
        product.setDoshaSuitability(dto.getDoshaSuitability());
        product.setBotanicalIngredients(dto.getBotanicalIngredients());
        product.setPublished(dto.isPublished());

        product = productRepository.save(product);
        return new ProductDto(product);
    }

    @Transactional
    public void deleteProductSoft(Long authenticatedBusinessId, Long productId) {
        Product product = productRepository.findByIdAndArchivedFalse(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));

        // Multi-tenant check
        if (!product.getBusinessId().equals(authenticatedBusinessId)) {
            throw new MultiTenantViolationException("Unauthorized: Product belongs to another business tenant");
        }

        // Soft deletion mechanism (Section 6.3)
        product.setArchived(true);
        product.setPublished(false);
        productRepository.save(product);
    }

    private void validateImageAssets(String imagesJson) {
        // Enforce asset limits & format (FR-11)
        if (imagesJson != null && imagesJson.length() > 5 * 1024 * 1024) {
            throw new IllegalArgumentException("Asset metadata exceeds maximum allowed payload limit (5MB)");
        }
    }
}
