package com.example.ecommerce.infrastructure.payment.strategy;

import com.example.ecommerce.domain.model.Payment;
import com.example.ecommerce.domain.model.PaymentMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PixPaymentStrategy implements PaymentStrategy {

    private static final Logger log = LoggerFactory.getLogger(PixPaymentStrategy.class);

    @Override
    public PaymentMethod getSupportedMethod() {
        return PaymentMethod.PIX;
    }

    @Override
    public PaymentResult process(Payment payment) {
        log.info("Processing PIX payment: paymentId={}, amount={}", payment.getId(), payment.getAmount());
        String transactionId = "PIX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new PaymentResult(true, transactionId, "PIX payment approved");
    }

    @Override
    public PaymentResult refund(Payment payment) {
        log.info("Refunding PIX payment: paymentId={}", payment.getId());
        return new PaymentResult(true, payment.getProviderTransactionId(), "PIX payment refunded");
    }
}
