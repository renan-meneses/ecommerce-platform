package com.example.ecommerce.infrastructure.payment.strategy;

import com.example.ecommerce.domain.model.Payment;
import com.example.ecommerce.domain.model.PaymentMethod;

import java.util.Optional;

public interface PaymentStrategy {

    PaymentMethod getSupportedMethod();

    PaymentResult process(Payment payment);

    PaymentResult refund(Payment payment);

    record PaymentResult(boolean success, String providerTransactionId, String message) {}
}
