package com.example.ecommerce.infrastructure.kafka.event;

import java.time.Instant;

public class AuditLoggedEvent extends BaseEvent {

    private AuditPayload payload;

    public AuditLoggedEvent() {
        super();
        setEventType("AUDIT_LOGGED");
        setVersion(1);
    }

    public AuditLoggedEvent(String correlationId, AuditPayload payload) {
        super("AUDIT_LOGGED", correlationId, 1);
        this.payload = payload;
    }

    public AuditPayload getPayload() { return payload; }
    public void setPayload(AuditPayload payload) { this.payload = payload; }

    public static class AuditPayload {
        private String action;
        private String resourceType;
        private Long resourceId;
        private Long userId;
        private String details;
        private Instant occurredAt;

        public String getAction() { return action; }
        public void setAction(String action) { this.action = action; }
        public String getResourceType() { return resourceType; }
        public void setResourceType(String resourceType) { this.resourceType = resourceType; }
        public Long getResourceId() { return resourceId; }
        public void setResourceId(Long resourceId) { this.resourceId = resourceId; }
        public Long getUserId() { return userId; }
        public void setUserId(Long userId) { this.userId = userId; }
        public String getDetails() { return details; }
        public void setDetails(String details) { this.details = details; }
        public Instant getOccurredAt() { return occurredAt; }
        public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    }
}
