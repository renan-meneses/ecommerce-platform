package com.example.ecommerce.infrastructure.payment.strategy;

import com.example.ecommerce.domain.model.Payment;
import com.example.ecommerce.domain.model.PaymentMethod;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class CreditCardPaymentStrategy implements PaymentStrategy {

    private static final Logger log = LoggerFactory.getLogger(CreditCardPaymentStrategy.class);

    @Override
    public PaymentMethod getSupportedMethod() {
        return PaymentMethod.CREDIT_CARD;
    }

    @Override
    public PaymentResult process(Payment payment) {
        log.info("Processing credit card payment: paymentId={}, amount={}", payment.getId(), payment.getAmount());
        String transactionId = UUID.randomUUID().toString();
        return new PaymentResult(true, transactionId, "Credit card payment approved");
    }

    @Override
    public PaymentResult refund(Payment payment) {
        log.info("Refunding credit card payment: paymentId={}, amount={}", payment.getId(), payment.getAmount());
        return new PaymentResult(true, payment.getProviderTransactionId(), "Credit card payment refunded");
    }
}
