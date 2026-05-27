package com.example.ecommerce.infrastructure.kafka.event;

public class InventoryFailedEvent extends BaseEvent {

    private InventoryFailedPayload payload;

    public InventoryFailedEvent() {
        super();
        setEventType("INVENTORY_FAILED");
        setVersion(1);
    }

    public InventoryFailedEvent(String correlationId, InventoryFailedPayload payload) {
        super("INVENTORY_FAILED", correlationId, 1);
        this.payload = payload;
    }

    public InventoryFailedPayload getPayload() { return payload; }
    public void setPayload(InventoryFailedPayload payload) { this.payload = payload; }

    public static class InventoryFailedPayload {
        private Long orderId;
        private Long productId;
        private Integer requestedQuantity;
        private Integer availableQuantity;
        private String reason;

        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getRequestedQuantity() { return requestedQuantity; }
        public void setRequestedQuantity(Integer requestedQuantity) { this.requestedQuantity = requestedQuantity; }
        public Integer getAvailableQuantity() { return availableQuantity; }
        public void setAvailableQuantity(Integer availableQuantity) { this.availableQuantity = availableQuantity; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
    }
}
