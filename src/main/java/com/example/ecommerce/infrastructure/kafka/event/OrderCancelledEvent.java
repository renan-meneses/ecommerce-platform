package com.example.ecommerce.infrastructure.kafka.event;

public class OrderCancelledEvent extends BaseEvent {

    private OrderCancelledPayload payload;

    public OrderCancelledEvent() {
        super();
        setEventType("ORDER_CANCELLED");
        setVersion(1);
    }

    public OrderCancelledEvent(String correlationId, OrderCancelledPayload payload) {
        super("ORDER_CANCELLED", correlationId, 1);
        this.payload = payload;
    }

    public OrderCancelledPayload getPayload() { return payload; }
    public void setPayload(OrderCancelledPayload payload) { this.payload = payload; }

    public static class OrderCancelledPayload {
        private Long orderId;
        private Long userId;
        private String reason;

        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
