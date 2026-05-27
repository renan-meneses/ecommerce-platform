package com.example.ecommerce.infrastructure.kafka.producer;

import com.example.ecommerce.infrastructure.outbox.OutboxService;
import com.example.ecommerce.infrastructure.persistence.entity.OutboxEventEntity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class KafkaOutboxPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaOutboxPublisher.class);
    private final OutboxService outboxService;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaOutboxPublisher(OutboxService outboxService, KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxService = outboxService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "${ecommerce.outbox.poll-interval-ms:1000}")
    public void publishPendingEvents() {
        List<OutboxEventEntity> pendingEvents = outboxService.findUnpublishedEvents();

        for (OutboxEventEntity event : pendingEvents) {
            try {
                kafkaTemplate.send(event.getTopic(), event.getEventId(), event.getPayload())
                        .whenComplete((result, ex) -> {
                            if (ex == null) {
                                outboxService.markAsPublished(event.getId());
                                log.debug("Published outbox event {} to topic {}",
                                        event.getEventId(), event.getTopic());
                            } else {
                                log.error("Failed to publish outbox event {} to topic {}",
                                        event.getEventId(), event.getTopic(), ex);
                            }
                        });
            } catch (Exception e) {
                log.error("Error publishing outbox event {} to topic {}",
                        event.getEventId(), event.getTopic(), e);
            }
        }
    }
}
