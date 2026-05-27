package com.example.ecommerce.domain.exception;

public class CartNotFoundException extends RuntimeException {
    private final Long userId;

    public CartNotFoundException(Long userId) {
        super("Cart not found for user: " + userId);
        this.userId = userId;
    }

    public Long getUserId() { return userId; }
}
