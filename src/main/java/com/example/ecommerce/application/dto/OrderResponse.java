package com.example.ecommerce.application.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
        Long id,
        Long userId,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        String status,
        String paymentStatus,
        String trackingCode,
        Instant createdAt,
        Instant updatedAt
) {
}
