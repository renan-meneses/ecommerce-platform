package com.example.ecommerce.domain.event;

import java.time.Instant;
import java.util.UUID;

public class OrderCancelledDomainEvent implements DomainEvent {

    private final String eventId;
    private final String eventType = "ORDER_CANCELLED";
    private final String correlationId;
    private final int version = 1;
    private final Instant occurredAt;
    private final OrderCancelledPayload payload;

    public OrderCancelledDomainEvent(Long orderId, Long userId, String reason, String correlationId) {
        this.eventId = UUID.randomUUID().toString();
        this.correlationId = correlationId;
        this.occurredAt = Instant.now();
        this.payload = new OrderCancelledPayload(orderId, userId, reason);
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
    public OrderCancelledPayload getPayload() { return payload; }

    public record OrderCancelledPayload(Long orderId, Long userId, String reason) {}
}
