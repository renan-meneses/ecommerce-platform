package com.example.ecommerce.application.dto;

import java.time.Instant;

public record ReviewResponse(
        Long id,
        Long userId,
        Long productId,
        Long orderId,
        Integer rating,
        String comment,
        Instant createdAt,
        Instant updatedAt
) {
}
