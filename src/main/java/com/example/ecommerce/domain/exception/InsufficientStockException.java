package com.example.ecommerce.domain.exception;

public class InsufficientStockException extends RuntimeException {
    private final Long productId;
    private final Integer available;
    private final Integer requested;

    public InsufficientStockException(Long productId, Integer available, Integer requested) {
        super("Insufficient stock for product " + productId + ": available=" + available + ", requested=" + requested);
        this.productId = productId;
        this.available = available;
        this.requested = requested;
    }

    public Long getProductId() { return productId; }
    public Integer getAvailable() { return available; }
    public Integer getRequested() { return requested; }
}
