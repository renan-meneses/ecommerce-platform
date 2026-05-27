package com.example.ecommerce.infrastructure.kafka.consumer;

import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import com.example.ecommerce.infrastructure.kafka.event.AuditLoggedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class AuditEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditEventConsumer.class);

    @KafkaListener(topics = KafkaTopics.AUDIT_LOGGED, groupId = "ecommerce-audit-group")
    public void consumeAuditLog(AuditLoggedEvent event, Acknowledgment ack) {
        try {
            log.info("Audit: action={}, resourceType={}, resourceId={}, userId={}",
                    event.getPayload().getAction(),
                    event.getPayload().getResourceType(),
                    event.getPayload().getResourceId(),
                    event.getPayload().getUserId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing audit event", e);
            ack.acknowledge();
        }
    }
}
