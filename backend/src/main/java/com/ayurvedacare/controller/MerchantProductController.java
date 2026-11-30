package com.ayurvedacare.controller;

import com.ayurvedacare.dto.ProductDto;
import com.ayurvedacare.exception.ResourceNotFoundException;
import com.ayurvedacare.model.Business;
import com.ayurvedacare.repository.BusinessRepository;
import com.ayurvedacare.security.CustomUserPrincipal;
import com.ayurvedacare.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/merchant")
public class MerchantProductController {

    private final ProductService productService;
    private final BusinessRepository businessRepository;

    public MerchantProductController(ProductService productService, BusinessRepository businessRepository) {
        this.productService = productService;
        this.businessRepository = businessRepository;
    }

    @GetMapping("/products")
    public ResponseEntity<List<ProductDto>> getMyProducts(@AuthenticationPrincipal CustomUserPrincipal principal) {
        Long businessId = principal.getBusinessId();
        if (businessId == null) {
            throw new IllegalArgumentException("Authenticated user has no associated business tenant");
        }
        return ResponseEntity.ok(productService.getMerchantProducts(businessId));
    }

    @PostMapping("/products")
    public ResponseEntity<ProductDto> createProduct(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @Valid @RequestBody ProductDto dto
    ) {
        Long businessId = principal.getBusinessId();
        if (businessId == null) {
            throw new IllegalArgumentException("Authenticated user has no associated business tenant");
        }
        ProductDto created = productService.createProduct(businessId, dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/products/{productId}")
    public ResponseEntity<ProductDto> updateProduct(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long productId,
            @Valid @RequestBody ProductDto dto
    ) {
        Long businessId = principal.getBusinessId();
        return ResponseEntity.ok(productService.updateProduct(businessId, productId, dto));
    }

    @DeleteMapping("/products/{productId}")
    public ResponseEntity<Void> deleteProduct(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @PathVariable Long productId
    ) {
        Long businessId = principal.getBusinessId();
        productService.deleteProductSoft(businessId, productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/storefront")
    public ResponseEntity<Business> getStorefrontDetails(@AuthenticationPrincipal CustomUserPrincipal principal) {
        Long businessId = principal.getBusinessId();
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business tenant not found"));
        return ResponseEntity.ok(business);
    }

    @PutMapping("/storefront")
    public ResponseEntity<Business> updateStorefrontDetails(
            @AuthenticationPrincipal CustomUserPrincipal principal,
            @RequestBody Business update
    ) {
        Long businessId = principal.getBusinessId();
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business tenant not found"));

        if (update.getName() != null) business.setName(update.getName().trim());
        if (update.getDescription() != null) business.setDescription(update.getDescription());
        if (update.getLogoUrl() != null) business.setLogoUrl(update.getLogoUrl());
        if (update.getTagline() != null) business.setTagline(update.getTagline());
        if (update.getContactEmail() != null) business.setContactEmail(update.getContactEmail());
        if (update.getContactPhone() != null) business.setContactPhone(update.getContactPhone());
        if (update.getShippingPolicy() != null) business.setShippingPolicy(update.getShippingPolicy());
        if (update.getReturnPolicy() != null) business.setReturnPolicy(update.getReturnPolicy());
        if (update.getDisclaimerPolicy() != null) business.setDisclaimerPolicy(update.getDisclaimerPolicy());

        return ResponseEntity.ok(businessRepository.save(business));
    }
}
