package com.example.ecommerce.infrastructure.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    @Bean
    public NewTopic orderCreatedTopic() {
        return createTopic(KafkaTopics.ORDER_CREATED, 3, 1);
    }

    @Bean
    public NewTopic orderCancelledTopic() {
        return createTopic(KafkaTopics.ORDER_CANCELLED, 3, 1);
    }

    @Bean
    public NewTopic paymentRequestedTopic() {
        return createTopic(KafkaTopics.PAYMENT_REQUESTED, 3, 1);
    }

    @Bean
    public NewTopic paymentApprovedTopic() {
        return createTopic(KafkaTopics.PAYMENT_APPROVED, 3, 1);
    }

    @Bean
    public NewTopic paymentDeclinedTopic() {
        return createTopic(KafkaTopics.PAYMENT_DECLINED, 3, 1);
    }

    @Bean
    public NewTopic inventoryReservedTopic() {
        return createTopic(KafkaTopics.INVENTORY_RESERVED, 3, 1);
    }

    @Bean
    public NewTopic inventoryFailedTopic() {
        return createTopic(KafkaTopics.INVENTORY_FAILED, 3, 1);
    }

    @Bean
    public NewTopic notificationRequestedTopic() {
        return createTopic(KafkaTopics.NOTIFICATION_REQUESTED, 3, 1);
    }

    @Bean
    public NewTopic auditLoggedTopic() {
        return createTopic(KafkaTopics.AUDIT_LOGGED, 3, 1);
    }

    @Bean
    public NewTopic orderCreatedDlqTopic() {
        return createTopic(KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.ORDER_CREATED, 1, 1);
    }

    @Bean
    public NewTopic paymentRequestedDlqTopic() {
        return createTopic(KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.PAYMENT_REQUESTED, 1, 1);
    }

    @Bean
    public NewTopic paymentApprovedDlqTopic() {
        return createTopic(KafkaTopics.DEAD_LETTER_PREFIX + KafkaTopics.PAYMENT_APPROVED, 1, 1);
    }

    private NewTopic createTopic(String name, int partitions, int replicas) {
        return TopicBuilder.name(name)
                .partitions(partitions)
                .replicas(replicas)
                .config("min.insync.replicas", "1")
                .config("retention.ms", "604800000")
                .build();
    }
}
