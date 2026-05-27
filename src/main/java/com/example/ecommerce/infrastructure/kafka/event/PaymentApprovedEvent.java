package com.example.ecommerce.infrastructure.kafka.event;

import java.math.BigDecimal;

public class PaymentApprovedEvent extends BaseEvent {

    private PaymentApprovedPayload payload;

    public PaymentApprovedEvent() {
        super();
        setEventType("PAYMENT_APPROVED");
        setVersion(1);
    }

    public PaymentApprovedEvent(String correlationId, PaymentApprovedPayload payload) {
        super("PAYMENT_APPROVED", correlationId, 1);
        this.payload = payload;
    }

    public PaymentApprovedPayload getPayload() { return payload; }
    public void setPayload(PaymentApprovedPayload payload) { this.payload = payload; }

    public static class PaymentApprovedPayload {
        private Long paymentId;
        private Long orderId;
        private String providerTransactionId;
        private BigDecimal amount;

        public Long getPaymentId() { return paymentId; }
        public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public String getProviderTransactionId() { return providerTransactionId; }
        public void setProviderTransactionId(String providerTransactionId) { this.providerTransactionId = providerTransactionId; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
    }
}
