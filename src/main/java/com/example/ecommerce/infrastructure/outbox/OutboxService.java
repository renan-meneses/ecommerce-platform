package com.example.ecommerce.infrastructure.outbox;

import com.example.ecommerce.infrastructure.persistence.entity.OutboxEventEntity;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataOutboxEventRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class OutboxService {

    private final SpringDataOutboxEventRepository outboxEventRepository;

    public OutboxService(SpringDataOutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public void saveEvent(String eventId, String eventType, String aggregateId,
                          String correlationId, String payload, String topic, int version) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.setEventId(eventId);
        entity.setEventType(eventType);
        entity.setAggregateId(aggregateId);
        entity.setCorrelationId(correlationId);
        entity.setPayload(payload);
        entity.setTopic(topic);
        entity.setVersion(version);
        entity.setPublished(false);
        outboxEventRepository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<OutboxEventEntity> findUnpublishedEvents() {
        return outboxEventRepository.findByPublishedFalseOrderByCreatedAtAsc();
    }

    @Transactional
    public void markAsPublished(Long id) {
        outboxEventRepository.findById(id).ifPresent(entity -> {
            entity.setPublished(true);
            entity.setPublishedAt(Instant.now());
            outboxEventRepository.save(entity);
        });
    }
}
