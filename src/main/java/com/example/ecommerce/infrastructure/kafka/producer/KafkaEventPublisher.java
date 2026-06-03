package com.example.ecommerce.infrastructure.kafka.producer;

import com.example.ecommerce.application.port.out.EventPublisher;
import com.example.ecommerce.domain.event.DomainEvent;
import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import com.example.ecommerce.infrastructure.kafka.event.*;
import com.example.ecommerce.infrastructure.outbox.OutboxService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class KafkaEventPublisher implements EventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);
    private final OutboxService outboxService;
    private final ObjectMapper objectMapper;

    public KafkaEventPublisher(OutboxService outboxService, ObjectMapper objectMapper) {
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(DomainEvent event) {
        try {
            String payload = objectMapper.writeValueAsString(event.getPayload());
            String topic = resolveTopic(event.getEventType());
            String aggregateId = event.getPayload() != null ?
                    String.valueOf(getAggregateId(event)) : null;

            outboxService.saveEvent(
                    event.getEventId(),
                    event.getEventType(),
                    aggregateId,
                    event.getCorrelationId(),
                    payload,
                    topic,
                    event.getVersion()
            );
        } catch (JsonProcessingException e) {
            log.error("Failed to serialize event payload for eventType={}", event.getEventType(), e);
            throw new RuntimeException("Failed to serialize event payload", e);
        }
    }

    private String resolveTopic(String eventType) {
        return switch (eventType) {
            case "ORDER_CREATED" -> KafkaTopics.ORDER_CREATED;
            case "ORDER_CANCELLED" -> KafkaTopics.ORDER_CANCELLED;
            case "PAYMENT_REQUESTED" -> KafkaTopics.PAYMENT_REQUESTED;
            case "PAYMENT_APPROVED" -> KafkaTopics.PAYMENT_APPROVED;
            case "PAYMENT_DECLINED" -> KafkaTopics.PAYMENT_DECLINED;
            case "INVENTORY_RESERVED" -> KafkaTopics.INVENTORY_RESERVED;
            case "INVENTORY_FAILED" -> KafkaTopics.INVENTORY_FAILED;
            case "NOTIFICATION_REQUESTED" -> KafkaTopics.NOTIFICATION_REQUESTED;
            case "AUDIT_LOGGED" -> KafkaTopics.AUDIT_LOGGED;
            default -> throw new IllegalArgumentException("Unknown event type: " + eventType);
        };
    }

    private Long getAggregateId(DomainEvent event) {
        return switch (event) {
            case com.example.ecommerce.domain.event.OrderCreatedDomainEvent e -> e.getPayload().orderId();
            case com.example.ecommerce.domain.event.OrderCancelledDomainEvent e -> e.getPayload().orderId();
            default -> null;
        };
    }
}
