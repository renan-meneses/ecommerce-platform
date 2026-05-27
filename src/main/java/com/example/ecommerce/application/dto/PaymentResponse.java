package com.example.ecommerce.application.dto;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentResponse(
        Long id,
        Long orderId,
        String method,
        String status,
        String providerTransactionId,
        BigDecimal amount,
        Instant createdAt
) {
}
