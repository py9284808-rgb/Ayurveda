package com.ayurvedacare.controller;

import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.Business;
import com.ayurvedacare.model.ClassicalForm;
import com.ayurvedacare.model.StoreStatus;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/storefront")
public class StorefrontController {

    private final BusinessRepository businessRepository;
    private final ProductService productService;

    public StorefrontController(BusinessRepository businessRepository, ProductService productService) {
        this.businessRepository = businessRepository;
        this.productService = productService;
    }

    @GetMapping("/list")
    public ResponseEntity<List<Business>> getActiveStorefronts() {
        return ResponseEntity.ok(businessRepository.findByStoreStatus(StoreStatus.PUBLISHED));
    }

    @GetMapping("/{slug}")
    public ResponseEntity<Business> getStorefrontBySlug(@PathVariable String slug) {
        Business business = businessRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Storefront not found: " + slug));
        return ResponseEntity.ok(business);
    }

    @GetMapping("/{slug}/products")
    public ResponseEntity<List<ProductDto>> getStorefrontProducts(
            @PathVariable String slug,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String dosha,
            @RequestParam(required = false) ClassicalForm form
    ) {
        Business business = businessRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Storefront not found: " + slug));

        return ResponseEntity.ok(productService.getStorefrontProducts(business.getId(), query, category, dosha, form));
    }

    @GetMapping("/{slug}/products/{productId}")
    public ResponseEntity<ProductDto> getStorefrontProductDetails(
            @PathVariable String slug,
            @PathVariable Long productId
    ) {
        Business business = businessRepository.findBySlug(slug)
                .orElseThrow(() -> new ResourceNotFoundException("Storefront not found: " + slug));

        return ResponseEntity.ok(productService.getStorefrontProduct(business.getId(), productId));
    }
}
