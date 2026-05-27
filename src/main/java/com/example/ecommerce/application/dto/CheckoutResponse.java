package com.example.ecommerce.application.dto;

import java.math.BigDecimal;

public record CheckoutResponse(
        Long orderId,
        String status,
        BigDecimal totalAmount,
        String trackingCode
) {
}
