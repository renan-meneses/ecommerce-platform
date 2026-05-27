package com.example.ecommerce.application.dto;

public record OrderTrackingResponse(
        Long orderId,
        String status,
        String paymentStatus,
        String trackingCode
) {
}
