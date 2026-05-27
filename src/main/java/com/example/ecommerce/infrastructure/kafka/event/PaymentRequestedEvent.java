package com.example.ecommerce.infrastructure.kafka.event;

import java.math.BigDecimal;

public class PaymentRequestedEvent extends BaseEvent {

    private PaymentRequestedPayload payload;

    public PaymentRequestedEvent() {
        super();
        setEventType("PAYMENT_REQUESTED");
        setVersion(1);
    }

    public PaymentRequestedEvent(String correlationId, PaymentRequestedPayload payload) {
        super("PAYMENT_REQUESTED", correlationId, 1);
        this.payload = payload;
    }

    public PaymentRequestedPayload getPayload() { return payload; }
    public void setPayload(PaymentRequestedPayload payload) { this.payload = payload; }

    public static class PaymentRequestedPayload {
        private Long paymentId;
        private Long orderId;
        private Long userId;
        private BigDecimal amount;
        private String paymentMethod;

        public Long getPaymentId() { return paymentId; }
        public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public String getPaymentMethod() { return paymentMethod; }
        public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    }
}
