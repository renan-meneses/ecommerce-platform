package com.example.ecommerce.infrastructure.kafka.config;

public final class KafkaTopics {

    public static final String ORDER_CREATED = "order.created";
    public static final String ORDER_CANCELLED = "order.cancelled";
    public static final String PAYMENT_REQUESTED = "payment.requested";
    public static final String PAYMENT_APPROVED = "payment.approved";
    public static final String PAYMENT_DECLINED = "payment.declined";
    public static final String INVENTORY_RESERVED = "inventory.reserved";
    public static final String INVENTORY_FAILED = "inventory.failed";
    public static final String NOTIFICATION_REQUESTED = "notification.requested";
    public static final String AUDIT_LOGGED = "audit.logged";

    public static final String DEAD_LETTER_PREFIX = "dlq.";

    private KafkaTopics() {}
}
