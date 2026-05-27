package com.example.ecommerce.domain.exception;

public class DuplicateCheckoutException extends RuntimeException {
    private final String idempotencyKey;

    public DuplicateCheckoutException(String idempotencyKey) {
        super("Duplicate checkout request: " + idempotencyKey);
        this.idempotencyKey = idempotencyKey;
    }

    public String getIdempotencyKey() { return idempotencyKey; }
}
