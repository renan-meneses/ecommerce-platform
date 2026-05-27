package com.example.ecommerce.infrastructure.kafka.event;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;

import java.time.Instant;
import java.util.UUID;

@JsonIgnoreProperties(ignoreUnknown = true)
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "eventType")
@JsonSubTypes({
    @JsonSubTypes.Type(value = OrderCreatedEvent.class, name = "ORDER_CREATED"),
    @JsonSubTypes.Type(value = OrderCancelledEvent.class, name = "ORDER_CANCELLED"),
    @JsonSubTypes.Type(value = PaymentRequestedEvent.class, name = "PAYMENT_REQUESTED"),
    @JsonSubTypes.Type(value = PaymentApprovedEvent.class, name = "PAYMENT_APPROVED"),
    @JsonSubTypes.Type(value = PaymentDeclinedEvent.class, name = "PAYMENT_DECLINED"),
    @JsonSubTypes.Type(value = InventoryReservedEvent.class, name = "INVENTORY_RESERVED"),
    @JsonSubTypes.Type(value = InventoryFailedEvent.class, name = "INVENTORY_FAILED"),
    @JsonSubTypes.Type(value = NotificationRequestedEvent.class, name = "NOTIFICATION_REQUESTED"),
    @JsonSubTypes.Type(value = AuditLoggedEvent.class, name = "AUDIT_LOGGED")
})
public abstract class BaseEvent {

    private String eventId;
    private String eventType;
    private String correlationId;
    private int version;
    private Instant occurredAt;

    protected BaseEvent() {
        this.eventId = UUID.randomUUID().toString();
        this.occurredAt = Instant.now();
    }

    protected BaseEvent(String eventType, String correlationId, int version) {
        this.eventId = UUID.randomUUID().toString();
        this.eventType = eventType;
        this.correlationId = correlationId;
        this.version = version;
        this.occurredAt = Instant.now();
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}
