# Kafka Topics Documentation

## Topic Overview

The ecommerce platform uses Kafka as its event backbone for asynchronous communication between services. All topics use JSON serialization with Spring Kafka's `JsonSerializer`/`JsonDeserializer`.

### Topic Map

```
┌────────────────────────────────────────────────────────────────────────┐
│                          Ecommerce Kafka                               │
│                                                                        │
│  ┌──────────────┐    ┌───────────────┐    ┌──────────────────────┐    │
│  │ order.created │───▶│ Payment       │───▶│ payment.approved    │    │
│  └──────────────┘    │ Service       │    │ payment.declined    │    │
│                      │ Consumer      │    └──────────┬───────────┘    │
│  ┌──────────────┐    └───────────────┘               │                 │
│  │order.cancelled│                                    ▼                 │
│  └──────┬───────┘                          ┌──────────────────┐        │
│         │                                  │  Inventory       │        │
│         │                                  │  Service         │        │
│         └──────────► Notification ◄────────│ Consumer         │        │
│                      Service               └──────────────────┘        │
│                      Consumer                                          │
│                                                                        │
│  DLQ Topics: dlq.order.created, dlq.payment.requested,                │
│              dlq.payment.approved                                      │
└────────────────────────────────────────────────────────────────────────┘
```

## Topics Definition

### `order.created`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 (single broker dev, 3+ in production) |
| **Retention** | 168 hours (7 days) |
| **min.insync.replicas** | 1 |
| **Purpose** | Published when a customer successfully completes checkout |

**Producers**: `OrderService.checkout()` via `KafkaEventPublisher` -> `OutboxService` -> `KafkaOutboxPublisher`

**Consumers**: `OrderEventConsumer` (order group), `PaymentEventConsumer` (payment group)

**Schema** (`OrderCreatedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "ORDER_CREATED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "orderId": 12345,
    "userId": 42,
    "totalAmount": 299.99,
    "trackingCode": "TRK-A1B2C3D4",
    "items": [
      {
        "productId": 100,
        "productName": "Wireless Headphones",
        "quantity": 1,
        "unitPrice": 299.99
      }
    ]
  }
}
```

---

### `order.cancelled`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when a customer cancels an order |

**Producers**: `OrderService.cancelOrder()`

**Consumers**: `OrderEventConsumer`, `NotificationRequestService`

**Schema** (`OrderCancelledEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "ORDER_CANCELLED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "orderId": 12345,
    "userId": 42,
    "reason": "Cancelled by user"
  }
}
```

---

### `payment.requested`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when payment processing should begin for an order |

**Producers**: `PaymentService.processPayment()`

**Consumers**: `PaymentEventConsumer` (delegates to payment provider via strategy)

**Schema** (`PaymentRequestedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "PAYMENT_REQUESTED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "paymentId": 500,
    "orderId": 12345,
    "method": "CREDIT_CARD",
    "amount": 299.99
  }
}
```

---

### `payment.approved`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when a payment is successfully approved by the provider |

**Producers**: Payment strategy implementations

**Consumers**: `OrderEventConsumer` (triggers order status change), `InventoryService`

**Schema** (`PaymentApprovedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "PAYMENT_APPROVED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "paymentId": 500,
    "orderId": 12345,
    "providerTransactionId": "txn_abc123xyz"
  }
}
```

---

### `payment.declined`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when a payment is declined by the provider |

**Producers**: Payment strategy implementations

**Consumers**: `OrderEventConsumer` (triggers order failure), `NotificationService`

**Schema** (`PaymentDeclinedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "PAYMENT_DECLINED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "paymentId": 500,
    "orderId": 12345,
    "reason": "insufficient_funds"
  }
}
```

---

### `inventory.reserved`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when inventory is successfully reserved after payment approval |

**Producers**: `InventoryService` (simulated within `OrderService.reserveStock()`)

**Consumers**: `OrderEventConsumer`

**Schema** (`InventoryReservedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "INVENTORY_RESERVED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "orderId": 12345,
    "productId": 100,
    "quantity": 1
  }
}
```

---

### `inventory.failed`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when inventory reservation fails |

**Consumers**: `OrderEventConsumer` (triggers order cancellation)

**Schema** (`InventoryFailedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "INVENTORY_FAILED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "orderId": 12345,
    "productId": 100,
    "reason": "Out of stock"
  }
}
```

---

### `notification.requested`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published when a notification should be sent to a user |

**Producers**: Various services after critical events

**Consumers**: `NotificationService` (external integration)

**Schema** (`NotificationRequestedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "NOTIFICATION_REQUESTED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "userId": 42,
    "type": "ORDER_CONFIRMATION",
    "title": "Order Confirmed",
    "body": "Your order #12345 has been confirmed.",
    "channel": "EMAIL"
  }
}
```

---

### `audit.logged`

| Property | Value |
|----------|-------|
| **Partitions** | 3 |
| **Replication Factor** | 1 |
| **Retention** | 168 hours |
| **Purpose** | Published for centralized audit logging across services |

**Producers**: `DatabaseAuditLogger`

**Consumers**: `AuditEventConsumer` (centralized audit log aggregator)

**Schema** (`AuditLoggedEvent`):
```json
{
  "eventId": "UUID",
  "eventType": "AUDIT_LOGGED",
  "correlationId": "UUID",
  "version": 1,
  "occurredAt": "ISO-8601 timestamp",
  "payload": {
    "action": "CHECKOUT",
    "resourceType": "ORDER",
    "resourceId": 12345,
    "userId": 42,
    "details": "Checkout completed. Total: 299.99"
  }
}
```

## Producer / Consumer Responsibilities

### Producers
- **`KafkaEventPublisher`** (`infrastructure/kafka/producer/KafkaEventPublisher.java`): Implements `EventPublisher` port, serializes domain events to JSON, persists to `OutboxService` in the same transaction
- **`KafkaOutboxPublisher`** (`infrastructure/kafka/producer/KafkaOutboxPublisher.java`): Scheduled task (`@Scheduled`) that polls `outbox_events` for unpublished entries and sends them to Kafka topics
- **Producer Configuration**:
  - `key-serializer`: `StringSerializer`
  - `value-serializer`: `JsonSerializer`
  - `enable.idempotence: true` — prevents duplicate messages on retry
  - `acks: all` — ensures all in-sync replicas acknowledge
  - `retries: 3` — retries on transient broker errors
  - `compression.type: snappy` — reduces network bandwidth

### Consumers
- **`OrderEventConsumer`** (`infrastructure/kafka/consumer/OrderEventConsumer.java`): Consumes `order.created` and `inventory.reserved` events
- **`PaymentEventConsumer`** (`infrastructure/kafka/consumer/PaymentEventConsumer.java`): Consumes payment-related events
- **`AuditEventConsumer`** (`infrastructure/kafka/consumer/AuditEventConsumer.java`): Consumes audit events for centralized logging
- **`KafkaDeadLetterHandler`** (`infrastructure/kafka/consumer/KafkaDeadLetterHandler.java`): Consumes dead-letter topics
- **Consumer Configuration**:
  - `key-deserializer`: `StringDeserializer`
  - `value-deserializer`: `JsonDeserializer`
  - `spring.json.trusted.packages`: `com.example.ecommerce.*`
  - `enable.auto.commit: false` — manual acknowledgment
  - `auto.offset.reset: earliest` — replay from beginning on new consumer group
  - `isolation.level: read_committed` — only read committed messages
  - Listener concurrency: 3 (3 threads per consumer group)

## Retry Strategy

### Producer-side Retry
```
Producer sends message
        │
        ▼
   ┌──────────┐   No    ┌──────────────┐
   │ Success? │───────▶│ Retry (x3)    │
   └────┬─────┘        └──────┬────────┘
        │ Yes                 │ (3 failures)
        ▼                     ▼
   Continue          ┌──────────────────┐
                     │ Log error &      │
                     │ continue         │
                     └──────────────────┘
```

- 3 retries with default backoff (exponential: 1000ms, 2000ms, 4000ms)
- `enable.idempotence: true` ensures retries don't create duplicates
- `acks: all` prevents message loss on leader failure

### Consumer-side Retry & Error Handling
```
Kafka Listener receives message
        │
        ▼
   ┌────────────┐   Yes   ┌─────────────────────┐
   │ Processed?  │──────▶│ Acknowledge & skip   │
   └─────┬──────┘        └──────────────────────┘
         │ No
         ▼
   ┌──────────────┐   Success   ┌──────────────────────┐
   │ Process event │──────────▶│ Mark processed & ack  │
   └──────┬───────┘            └───────────────────────┘
          │ Failure
          ▼
   ┌────────────────────────────────────────────┐
   │ Log error, acknowledge, throw RuntimeException │
   └────────────────────────────────────────────┘
          │
          ▼
   Spring Kafka DefaultErrorHandler
          │ (after max retries)
          ▼
   Dead-letter topic (dlq.<original-topic>)
```

### Configuration (`spring.kafka.consumer.properties`)
```yaml
spring.kafka.listener.ack-mode: manual
```

The application does not use Spring's `@RetryableTopic` or `RetryTopicConfiguration` — retry is handled manually:
- On processing failure, the consumer logs the error and acknowledges
- A `RuntimeException` is thrown, which triggers Spring Kafka's error handler
- The error handler (default or custom) sends the record to the DLQ topic

## Dead-Letter Topic Strategy

### DLQ Topics
| Original Topic | DLQ Topic | Partitions | Purpose |
|---------------|-----------|------------|---------|
| `order.created` | `dlq.order.created` | 1 | Checkout events that failed processing |
| `payment.requested` | `dlq.payment.requested` | 1 | Payment processing failures |
| `payment.approved` | `dlq.payment.approved` | 1 | Approval event processing failures |

### DLQ Handler (`KafkaDeadLetterHandler`)
```java
@KafkaListener(topics = {
    "dlq.order.created",
    "dlq.payment.requested",
    "dlq.payment.approved"
}, groupId = "ecommerce-dlq-group")
public void handleDeadLetter(ConsumerRecord<String, String> record, Acknowledgment ack) {
    log.error("Dead letter event received: topic={}, key={}, value={}",
            record.topic(), record.key(), record.value());
    ack.acknowledge();
}
```

**DLQ Strategy**:
1. Messages that exceed retry limits are sent to `dlq.<topic>` topics
2. The `KafkaDeadLetterHandler` logs the failed message at ERROR level
3. DLQ topics have 1 partition (low throughput expected)
4. Manual intervention required: analyze logs, fix the issue, replay messages
5. DLQ messages are retained for 7 days (default retention)

## Idempotency Strategy for Consumers

### Consumer-Side Deduplication

Each consumer maintains a `processed_events` table in PostgreSQL:

```sql
CREATE TABLE processed_events (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(255) NOT NULL,
    consumer_group VARCHAR(255) NOT NULL,
    processed_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    UNIQUE(event_id, consumer_group)
);
```

### Processing Flow
```
1. Receive message with eventId
2. Check: SELECT EXISTS WHERE event_id = ? AND consumer_group = ?
3. If exists: skip (acknowledge immediately)
4. If not exists: 
   a. Process business logic
   b. INSERT INTO processed_events (event_id, consumer_group)
   c. Acknowledge message
```

### Why `UNIQUE(event_id, consumer_group)`?
- Prevents duplicate inserts from concurrent processing
- Enables at-least-once delivery with effectively-once processing semantics
- Each consumer group independently tracks its processed events

### Transactional Safety
```java
@KafkaListener(topics = KafkaTopics.ORDER_CREATED, groupId = "ecommerce-order-group")
@Transactional
public void consumeOrderCreated(OrderCreatedEvent event, Acknowledgment ack) {
    // Event dedup + business logic + mark as processed in the same transaction
    // If the transaction rolls back, the event will be reprocessed
    // If the transaction commits, the event is marked as processed
}
```

The `@Transactional` annotation ensures that the `processed_events` insert and any business logic changes happen atomically.

## Event Versioning Approach

### Version Field
Every `BaseEvent` has a `version` field (integer):
```java
public abstract class BaseEvent {
    private String eventId;
    private String eventType;
    private String correlationId;
    private int version;     // <-- version field
    private Instant occurredAt;
}
```

### Versioning Strategy

| Version | Change | Backward Compatible | Migration |
|---------|--------|---------------------|-----------|
| 1 | Initial schema | Yes | None needed |

### Evolution Rules
1. **Backward-compatible changes** (add optional fields): Increment minor version, consumers ignore unknown fields (`@JsonIgnoreProperties(ignoreUnknown = true)`)
2. **Breaking changes** (remove/rename fields): Create new event type (e.g., `OrderCreatedEventV2`) and publish to new topic
3. **Schema registry**: Future consideration — integrate Confluent Schema Registry with Avro or JSON Schema for formal schema management
4. **Deserialization safety**: `spring.json.trusted.packages` restricted to `com.example.ecommerce.*` and `spring.json.type.mapping` controls type resolution

### Type Mapping
Type mapping is defined in `application.yml`:
```yaml
spring.json.type.mapping: >
  order.created:com.example.ecommerce.infrastructure.kafka.event.OrderCreatedEvent,
  order.cancelled:com.example.ecommerce.infrastructure.kafka.event.OrderCancelledEvent,
  payment.requested:com.example.ecommerce.infrastructure.kafka.event.PaymentRequestedEvent,
  payment.approved:com.example.ecommerce.infrastructure.kafka.event.PaymentApprovedEvent,
  payment.declined:com.example.ecommerce.infrastructure.kafka.event.PaymentDeclinedEvent,
  inventory.reserved:com.example.ecommerce.infrastructure.kafka.event.InventoryReservedEvent,
  inventory.failed:com.example.ecommerce.infrastructure.kafka.event.InventoryFailedEvent,
  notification.requested:com.example.ecommerce.infrastructure.kafka.event.NotificationRequestedEvent,
  audit.logged:com.example.ecommerce.infrastructure.kafka.event.AuditLoggedEvent
```

This maps Kafka topic names to Java classes for polymorphic deserialization via Jackson's `@JsonTypeInfo` / `@JsonSubTypes` on `BaseEvent`.
