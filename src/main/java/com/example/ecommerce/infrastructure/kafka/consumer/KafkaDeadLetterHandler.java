package com.example.ecommerce.infrastructure.kafka.consumer;

import com.example.ecommerce.infrastructure.kafka.config.KafkaTopics;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class KafkaDeadLetterHandler {

    private static final Logger log = LoggerFactory.getLogger(KafkaDeadLetterHandler.class);

    @KafkaListener(topics = {
            KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.ORDER_CREATED,
            KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.PAYMENT_REQUESTED,
            KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.PAYMENT_APPROVED
    }, groupId = "ecommerce-dlq-group")
    public void handleDeadLetter(ConsumerRecord<String, String> record, Acknowledgment ack) {
        log.error("Dead letter event received: topic={}, key={}, value={}",
                record.topic(), record.key(), record.value());
        ack.acknowledge();
    }
}
