package com.example.ecommerce.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record ProductResponse(
        Long id,
        String name,
        String description,
        BigDecimal price,
        Integer stockQuantity,
        String category,
        boolean active,
        long version,
        Instant createdAt,
        Instant updatedAt
) {
}
