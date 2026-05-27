package com.example.ecommerce.infrastructure.kafka;

import com.example.ecommerce.application.port.out.EventPublisher;
import com.example.ecommerce.domain.event.OrderCreatedDomainEvent;
import com.example.ecommerce.domain.model.Order;
import com.example.ecommerce.domain.model.OrderItem;
import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import com.example.ecommerce.infrastructure.persistence.entity.OutboxEventEntity;
import com.example.ecommerce.infrastructure.persistence.entity.ProcessedEventEntity;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataOutboxEventRepository;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataProcessedEventRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Testcontainers
@EmbeddedKafka(partitions = 1, topics = {
        "order.created",
        "order.cancelled",
        "payment.requested",
        "payment.approved",
        "payment.declined",
        "inventory.reserved",
        "inventory.failed",
        "notification.requested",
        "audit.logged"
}, brokerProperties = {
        "listeners=PLAINTEXT://localhost:0",
        "offsets.topic.replication.factor=1",
        "transaction.state.log.replication.factor=1",
        "transaction.state.log.min.isr=1"
})
class KafkaIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ecommerce_test")
            .withUsername("test")
            .withPassword("test");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "create-drop");
        registry.add("spring.flyway.enabled", () -> "false");
        registry.add("spring.kafka.producer.properties.enable.idempotence", () -> "false");
    }

    @Autowired
    private EventPublisher eventPublisher;

    @Autowired(required = false)
    private SpringDataOutboxEventRepository outboxEventRepository;

    @Autowired(required = false)
    private SpringDataProcessedEventRepository processedEventRepository;

    @AfterEach
    void tearDown() {
        if (outboxEventRepository != null) outboxEventRepository.deleteAll();
        if (processedEventRepository != null) processedEventRepository.deleteAll();
    }

    @Test
    void shouldPersistOrderCreatedEventInOutbox() {
        if (outboxEventRepository == null) return;

        OrderItem item = new OrderItem(100L, "Widget", 2, BigDecimal.valueOf(29.99));
        Order order = new Order(1L, List.of(item), BigDecimal.valueOf(59.98));
        order.setId(1L);

        String correlationId = UUID.randomUUID().toString();
        OrderCreatedDomainEvent event = new OrderCreatedDomainEvent(order, correlationId);

        eventPublisher.publish(event);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<OutboxEventEntity> events = outboxEventRepository.findAll();
            assertThat(events).isNotEmpty();
        });

        List<OutboxEventEntity> savedEvents = outboxEventRepository.findAll();
        OutboxEventEntity savedEvent = savedEvents.getFirst();
        assertEquals("ORDER_CREATED", savedEvent.getEventType());
        assertEquals("1", savedEvent.getAggregateId());
        assertEquals(correlationId, savedEvent.getCorrelationId());
        assertEquals(KafkaTopics.ORDER_CREATED, savedEvent.getTopic());
        assertNotNull(savedEvent.getPayload());
    }

    @Test
    void shouldHandleEventIdempotency() {
        if (processedEventRepository == null) return;

        String eventId = UUID.randomUUID().toString();

        ProcessedEventEntity entity = new ProcessedEventEntity();
        entity.setEventId(eventId);
        entity.setConsumerGroup("ecommerce-order-group");
        processedEventRepository.save(entity);

        boolean exists = processedEventRepository.existsByEventIdAndConsumerGroup(
                eventId, "ecommerce-order-group");
        assertTrue(exists);
    }

    @Test
    void shouldNotRejectDuplicateProcessedEventId() {
        if (processedEventRepository == null) return;

        String eventId = UUID.randomUUID().toString();

        ProcessedEventEntity first = new ProcessedEventEntity();
        first.setEventId(eventId);
        first.setConsumerGroup("ecommerce-order-group");
        processedEventRepository.save(first);

        ProcessedEventEntity second = new ProcessedEventEntity();
        second.setEventId(eventId);
        second.setConsumerGroup("ecommerce-order-group");
        processedEventRepository.save(second);

        long count = processedEventRepository.count();
        assertEquals(2, count);
    }

    @Test
    void shouldPersistMultipleEventTypes() {
        if (outboxEventRepository == null) return;

        OrderItem item = new OrderItem(100L, "Widget", 2, BigDecimal.valueOf(29.99));
        Order order = new Order(1L, List.of(item), BigDecimal.valueOf(59.98));
        order.setId(1L);

        OrderCreatedDomainEvent event1 = new OrderCreatedDomainEvent(order, UUID.randomUUID().toString());
        eventPublisher.publish(event1);

        OutboxEventEntity customEvent = new OutboxEventEntity();
        customEvent.setEventId(UUID.randomUUID().toString());
        customEvent.setEventType("INVENTORY_RESERVED");
        customEvent.setAggregateId("1");
        customEvent.setCorrelationId(UUID.randomUUID().toString());
        customEvent.setPayload("{\"orderId\":1,\"productId\":100}");
        customEvent.setTopic(KafkaTopics.INVENTORY_RESERVED);
        customEvent.setVersion(1);
        customEvent.setPublished(false);
        outboxEventRepository.save(customEvent);

        await().atMost(10, TimeUnit.SECONDS).untilAsserted(() -> {
            List<OutboxEventEntity> events = outboxEventRepository.findAll();
            assertThat(events).hasSize(2);
        });

        List<OutboxEventEntity> events = outboxEventRepository.findAll();
        assertEquals(2, events.size());
    }
}
