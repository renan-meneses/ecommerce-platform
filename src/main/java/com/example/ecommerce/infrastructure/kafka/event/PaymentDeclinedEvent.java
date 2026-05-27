package com.example.ecommerce.infrastructure.kafka.event;

import java.math.BigDecimal;

public class PaymentDeclinedEvent extends BaseEvent {

    private PaymentDeclinedPayload payload;

    public PaymentDeclinedEvent() {
        super();
        setEventType("PAYMENT_DECLINED");
        setVersion(1);
    }

    public PaymentDeclinedEvent(String correlationId, PaymentDeclinedPayload payload) {
        super("PAYMENT_DECLINED", correlationId, 1);
        this.payload = payload;
    }

    public PaymentDeclinedPayload getPayload() { return payload; }
    public void setPayload(PaymentDeclinedPayload payload) { this.payload = payload; }

    public static class PaymentDeclinedPayload {
        private Long paymentId;
        private Long orderId;
        private BigDecimal amount;
        private String reason;

        public Long getPaymentId() { return paymentId; }
        public void setPaymentId(Long paymentId) { this.paymentId = paymentId; }
        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public BigDecimal getAmount() { return amount; }
        public void setAmount(BigDecimal amount) { this.amount = amount; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
