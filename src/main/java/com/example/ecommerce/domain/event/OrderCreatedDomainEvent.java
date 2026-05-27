package com.example.ecommerce.domain.event;

import com.example.ecommerce.domain.model.Order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public class OrderCreatedDomainEvent implements DomainEvent {

    private final String eventId;
    private final String eventType = "ORDER_CREATED";
    private final String correlationId;
    private final int version = 1;
    private final Instant occurredAt;
    private final OrderCreatedPayload payload;

    public OrderCreatedDomainEvent(Order order, String correlationId) {
        this.eventId = UUID.randomUUID().toString();
        this.correlationId = correlationId;
        this.occurredAt = Instant.now();
        this.payload = new OrderCreatedPayload(
                order.getId(),
                order.getUserId(),
                order.getTotalAmount(),
                order.getTrackingCode(),
                order.getItems().stream()
                        .map(item -> new OrderItemPayload(
                                item.getProductId(),
                                item.getProductName(),
                                item.getQuantity(),
                                item.getUnitPrice()))
                        .toList()
        );
    }

    @Override
    public String getEventId() { return eventId; }
    @Override
    public String getEventType() { return eventType; }
    @Override
    public String getCorrelationId() { return correlationId; }
    @Override
    public int getVersion() { return version; }
    @Override
    public Instant getOccurredAt() { return occurredAt; }
    @Override
    public OrderCreatedPayload getPayload() { return payload; }

    public record OrderCreatedPayload(
            Long orderId,
            Long userId,
            BigDecimal totalAmount,
            String trackingCode,
            List<OrderItemPayload> items
    ) {}

    public record OrderItemPayload(
            Long productId,
            String productName,
            Integer quantity,
            BigDecimal unitPrice
    ) {}
}
