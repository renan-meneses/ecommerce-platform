package com.example.ecommerce.application.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record PaymentWebhookRequest(
        @NotNull(message = "Order ID is required")
        Long orderId,

        @NotBlank(message = "Transaction ID is required")
        String providerTransactionId,

        @NotBlank(message = "Status is required")
        String status,

        String idempotencyKey
) {
}
