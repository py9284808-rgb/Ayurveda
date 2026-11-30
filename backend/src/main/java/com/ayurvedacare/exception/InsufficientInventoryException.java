package com.ayurvedacare.exception;

public class InsufficientInventoryException extends RuntimeException {
    private final Long productId;
    private final String productName;
    private final int requested;
    private final int available;

    public InsufficientInventoryException(Long productId, String productName, int requested, int available) {
        super(String.format("Insufficient inventory for product '%s' (ID %d). Requested: %d, Available: %d",
                productName != null ? productName : "Unknown", productId, requested, available));
        this.productId = productId;
        this.productName = productName;
        this.requested = requested;
        this.available = available;
    }

    public InsufficientInventoryException(Long productId) {
        super("Insufficient inventory for product ID " + productId);
        this.productId = productId;
        this.productName = "Product #" + productId;
        this.requested = 0;
        this.available = 0;
    }

    public Long getProductId() { return productId; }
    public String getProductName() { return productName; }
    public int getRequested() { return requested; }
    public int getAvailable() { return available; }
}
