package com.example.ecommerce.infrastructure.kafka.event;

public class InventoryReservedEvent extends BaseEvent {

    private InventoryPayload payload;

    public InventoryReservedEvent() {
        super();
        setEventType("INVENTORY_RESERVED");
        setVersion(1);
    }

    public InventoryReservedEvent(String correlationId, InventoryPayload payload) {
        super("INVENTORY_RESERVED", correlationId, 1);
        this.payload = payload;
    }

    public InventoryPayload getPayload() { return payload; }
    public void setPayload(InventoryPayload payload) { this.payload = payload; }

    public static class InventoryPayload {
        private Long orderId;
        private Long productId;
        private Integer quantity;

        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
    }
}
