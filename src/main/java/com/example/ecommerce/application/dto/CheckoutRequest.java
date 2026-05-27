package com.example.ecommerce.application.dto;

import com.example.ecommerce.domain.model.PaymentMethod;
import jakarta.validation.constraints.NotNull;

public record CheckoutRequest(
        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        String idempotencyKey
) {
}
