package com.example.ecommerce.infrastructure.kafka.consumer;

import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import com.example.ecommerce.infrastructure.kafka.event.PaymentApprovedEvent;
import com.example.ecommerce.infrastructure.kafka.event.PaymentDeclinedEvent;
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
public class PaymentEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(PaymentEventConsumer.class);
    private static final String CONSUMER_GROUP = "ecommerce-payment-group";

    private final SpringDataProcessedEventRepository processedEventRepository;

    public PaymentEventConsumer(SpringDataProcessedEventRepository processedEventRepository) {
        this.processedEventRepository = processedEventRepository;
    }

    @KafkaListener(topics = KafkaTopics.PAYMENT_REQUESTED, groupId = CONSUMER_GROUP)
    @Transactional
    public void consumePaymentRequested(PaymentRequestedEvent event, Acknowledgment ack) {
        if (isProcessed(event.getEventId())) {
            ack.acknowledge();
            return;
        }

        try {
            log.info("Processing payment request: paymentId={}, orderId={}, amount={}",
                    event.getPayload().getPaymentId(),
                    event.getPayload().getOrderId(),
                    event.getPayload().getAmount());

            markAsProcessed(event.getEventId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment request", e);
            ack.acknowledge();
            throw new RuntimeException("Failed to process payment request", e);
        }
    }

    @KafkaListener(topics = KafkaTopics.PAYMENT_APPROVED, groupId = CONSUMER_GROUP)
    @Transactional
    public void consumePaymentApproved(PaymentApprovedEvent event, Acknowledgment ack) {
        if (isProcessed(event.getEventId())) {
            ack.acknowledge();
            return;
        }
        try {
            log.info("Payment approved: paymentId={}, orderId={}, transactionId={}",
                    event.getPayload().getPaymentId(),
                    event.getPayload().getOrderId(),
                    event.getPayload().getProviderTransactionId());

            markAsProcessed(event.getEventId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment approved", e);
            ack.acknowledge();
        }
    }

    @KafkaListener(topics = KafkaTopics.PAYMENT_DECLINED, groupId = CONSUMER_GROUP)
    @Transactional
    public void consumePaymentDeclined(PaymentDeclinedEvent event, Acknowledgment ack) {
        if (isProcessed(event.getEventId())) {
            ack.acknowledge();
            return;
        }
        try {
            log.info("Payment declined: paymentId={}, orderId={}, reason={}",
                    event.getPayload().getPaymentId(),
                    event.getPayload().getOrderId(),
                    event.getPayload().getReason());

            markAsProcessed(event.getEventId());
            ack.acknowledge();
        } catch (Exception e) {
            log.error("Error processing payment declined", e);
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
