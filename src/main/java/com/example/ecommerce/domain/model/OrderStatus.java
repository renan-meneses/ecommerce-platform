package com.example.ecommerce.domain.model;

public enum OrderStatus {
    CREATED,
    PAYMENT_PENDING,
    PAYMENT_APPROVED,
    PROCESSING,
    SHIPPED,
    DELIVERED,
    CANCELLED,
    FAILED
}
