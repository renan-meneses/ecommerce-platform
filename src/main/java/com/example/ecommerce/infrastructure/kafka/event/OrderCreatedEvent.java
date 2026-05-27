package com.example.ecommerce.infrastructure.kafka.event;

import java.math.BigDecimal;
import java.util.List;

public class OrderCreatedEvent extends BaseEvent {

    private OrderPayload payload;

    public OrderCreatedEvent() {
        super();
        setEventType("ORDER_CREATED");
        setVersion(1);
    }

    public OrderCreatedEvent(String correlationId, OrderPayload payload) {
        super("ORDER_CREATED", correlationId, 1);
        this.payload = payload;
    }

    public OrderPayload getPayload() { return payload; }
    public void setPayload(OrderPayload payload) { this.payload = payload; }

    public static class OrderPayload {
        private Long orderId;
        private Long userId;
        private BigDecimal totalAmount;
        private String trackingCode;
        private List<OrderItemPayload> items;

        public Long getOrderId() { return orderId; }
        public void setOrderId(Long orderId) { this.orderId = orderId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }
        public String getTrackingCode() { return trackingCode; }
        public void setTrackingCode(String trackingCode) { this.trackingCode = trackingCode; }
        public List<OrderItemPayload> getItems() { return items; }
        public void setItems(List<OrderItemPayload> items) { this.items = items; }
    }

    public static class OrderItemPayload {
        private Long productId;
        private String productName;
        private Integer quantity;
        private BigDecimal unitPrice;

        public Long getProductId() { return productId; }
        public void setProductId(Long productId) { this.productId = productId; }
        public String getProductName() { return productName; }
        public void setProductName(String productName) { this.productName = productName; }
        public Integer getQuantity() { return quantity; }
        public void setQuantity(Integer quantity) { this.quantity = quantity; }
        public BigDecimal getUnitPrice() { return unitPrice; }
        public void setUnitPrice(BigDecimal unitPrice) { this.unitPrice = unitPrice; }
    }
}
