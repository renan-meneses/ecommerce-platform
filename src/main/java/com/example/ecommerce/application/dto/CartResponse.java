package com.example.ecommerce.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record CartResponse(
        Long id,
        Long userId,
        List<CartItemResponse> items,
        String status,
        BigDecimal totalAmount,
        Instant createdAt,
        Instant updatedAt
) {
}
