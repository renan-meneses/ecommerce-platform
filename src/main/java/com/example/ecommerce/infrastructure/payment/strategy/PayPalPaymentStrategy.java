package com.example.ecommerce.infrastructure.payment.strategy;

import com.example.ecommerce.domain.model.Payment;
import com.example.ecommerce.domain.model.PaymentMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class PayPalPaymentStrategy implements PaymentStrategy {

    private static final Logger log = LoggerFactory.getLogger(PayPalPaymentStrategy.class);

    @Override
    public PaymentMethod getSupportedMethod() {
        return PaymentMethod.PAYPAL;
    }

    @Override
    public PaymentResult process(Payment payment) {
        log.info("Processing PayPal payment: paymentId={}, amount={}", payment.getId(), payment.getAmount());
        String transactionId = "PP-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return new PaymentResult(true, transactionId, "PayPal payment approved");
    }

    @Override
    public PaymentResult refund(Payment payment) {
        log.info("Refunding PayPal payment: paymentId={}", payment.getId());
        return new PaymentResult(true, payment.getProviderTransactionId(), "PayPal payment refunded");
    }
}
