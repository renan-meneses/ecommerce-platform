package com.example.ecommerce.domain.exception;

public class PaymentNotFoundException extends RuntimeException {
    private final Long paymentId;

    public PaymentNotFoundException(Long paymentId) {
        super("Payment not found: " + paymentId);
        this.paymentId = paymentId;
    }

    public Long getPaymentId() { return paymentId; }
}
