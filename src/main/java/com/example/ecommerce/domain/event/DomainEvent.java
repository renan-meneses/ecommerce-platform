package com.example.ecommerce.domain.event;

import java.time.Instant;
import java.util.UUID;

public interface DomainEvent {
    String getEventId();
    String getEventType();
    String getCorrelationId();
    int getVersion();
    Instant getOccurredAt();
    Object getPayload();

    static String generateEventId() {
        return UUID.randomUUID().toString();
    }

    static String generateCorrelationId() {
        return UUID.randomUUID().toString();
    }
}
