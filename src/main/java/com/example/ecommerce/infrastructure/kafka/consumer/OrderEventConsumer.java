package com.example.ecommerce.infrastructure.kafka.consumer;

import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import com.example.ecommerce.infrastructure.kafka.event.InventoryReservedEvent;
import com.example.ecommerce.infrastructure.kafka.event.OrderCreatedEvent;
import com.example.ecommerce.infrastructure.kafka.event.PaymentRequestedEvent;
import com.example.ecommerce.infrastructure.persistence.entity.ProcessedEventEntity;
import com.example.ecommerce.infrastructure.persistence.repository.SpringDataProcessedEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OrderEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderEventConsumer.class);
    private static final String CONSUMER_GROUP = "ecommerce-order-group";

    private final SpringDataProcessedEventRepository processedEventRepository;

    public OrderEventConsumer(SpringDataProcessedEventRepository processedEventRepository) {
        this.processedEventRepository = processedEventRepository;
    }

    @KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = CONSUMER_GROUP)
    @Transactional
    public void consumeOrderCreated(OrderCreatedEvent event, Acknowledgment ack) {
        String eventId = event.getEventId();
        if (isProcessed(eventId)) {
            log.debug("Event {} already processed, skipping", eventId);
            ack.acknowledge();
            return;
        }

        try {
            log.info("Processing order created event: orderId={}, userId={}",
                    event.getPayload().getOrderId(), event.getPayload().getUserId());

            markAsProcessed(eventId);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing order created event: {}", eventId, e);
            ack.acknowledge();
            throw new RuntimeException("Failed to process order created event", e);
        }
    }

    @KafkaListener(topics = KafkaTopics.INVENTORY_RESERVED, groupId = CONSUMER_GROUP)
    @Transactional
    public void consumeInventoryReserved(InventoryReservedEvent event, Acknowledgment ack) {
        String eventId = event.getEventId();
        if (isProcessed(eventId)) {
            ack.acknowledge();
            return;
        }

        try {
            log.info("Inventory reserved: orderId={}, productId={}",
                    event.getPayload().getOrderId(), event.getPayload().getProductId());

            markAsProcessed(eventId);
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing inventory reserved event", e);
            ack.acknowledge();
        }
    }

    private boolean isProcessed(String eventId) {
        return processedEventRepository.existsByEventIdAndConsumerGroup(eventId, CONSUMER_GROUP);
    }

    private void markAsProcessed(String eventId) {
        ProcessedEventEntity entity = new ProcessedEventEntity();
        entity.setEventId(eventId);
        entity.setConsumerGroup(CONSUMER_GROUP);
        processedEventRepository.save(entity);
    }
}
