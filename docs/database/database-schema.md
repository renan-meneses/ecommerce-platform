# Database Schema Documentation

## Overview

PostgreSQL 16 with Flyway-managed migrations. All DDL changes are versioned and applied sequentially. Schema is in the default `public` schema.

## Entity Relationship Diagram (Textual)

```
┌─────────────────┐     ┌──────────────────┐     ┌─────────────────────┐
│      users      │1──N│      carts       │1──N│     cart_items      │
├─────────────────┤     ├──────────────────┤     ├─────────────────────┤
│ id (PK)         │     │ id (PK)          │     │ id (PK)             │
│ auth0_user_id   │     │ user_id (FK)     │     │ cart_id (FK)        │
│ name            │     │ status           │     │ product_id          │
│ email           │     │ created_at       │     │ product_name        │
│ role            │     │ updated_at       │     │ quantity            │
│ created_at      │     └──────────────────┘     │ unit_price          │
│ updated_at      │                               └─────────────────────┘
└──────┬──────────┘
       │
       │1
       │
       │N
┌──────┴──────────┐     ┌──────────────────┐     ┌─────────────────────┐
│     orders      │1──N│    order_items    │     │                     │
├─────────────────┤     ├──────────────────┤     │                     │
│ id (PK)         │     │ id (PK)          │     │                     │
│ user_id (FK)    │     │ order_id (FK)    │     │                     │
│ total_amount    │     │ product_id       │     │                     │
│ status          │     │ product_name     │     │                     │
│ payment_status  │     │ quantity         │     │                     │
│ tracking_code   │     │ unit_price       │     │                     │
│ created_at      │     └──────────────────┘     │                     │
│ updated_at      │                               │                     │
└──────┬──────────┘                               │                     │
       │1                                         │                     │
       │                                          │                     │
       │1                                         │                     │
┌──────┴──────────┐                               │                     │
│    payments     │                               │                     │
├─────────────────┤                               │                     │
│ id (PK)         │                               │                     │
│ order_id (FK)   │                               │                     │
│ method          │                               │                     │
│ status          │                               │                     │
│ provider_tx_id  │                               │                     │
│ amount          │                               │                     │
│ created_at      │                               │                     │
│ updated_at      │                               │                     │
└─────────────────┘                               │                     │
                                                   │                     │
┌─────────────────┐     ┌──────────────────┐       │                     │
│    products     │1──N│     reviews       │───────┘ (order_id FK)      │
├─────────────────┤     ├──────────────────┤                             │
│ id (PK)         │     │ id (PK)          │                             │
│ name            │     │ user_id (FK)     │                             │
│ description     │     │ product_id (FK)  │                             │
│ price           │     │ order_id (FK)    │                             │
│ stock_quantity  │     │ rating (1-5)     │                             │
│ category        │     │ comment          │                             │
│ active          │     │ created_at       │                             │
│ version         │     │ updated_at       │                             │
│ created_at      │     └──────────────────┘                             │
│ updated_at      │                                                      │
└─────────────────┘                                                      │
                                                                         │
┌──────────────────────────────┐  ┌──────────────────────────────────┐   │
│       outbox_events          │  │       processed_events           │   │
├──────────────────────────────┤  ├──────────────────────────────────┤   │
│ id (PK)                      │  │ id (PK)                         │   │
│ event_id (UNIQUE)            │  │ event_id (not null)             │   │
│ event_type                   │  │ consumer_group (not null)       │   │
│ aggregate_id                 │  │ processed_at                    │   │
│ correlation_id               │  │ UNIQUE(event_id, consumer_group)│   │
│ payload (TEXT)               │  └──────────────────────────────────┘   │
│ topic                        │                                        │
│ version                      │  ┌──────────────────────────────────┐   │
│ published (boolean)          │  │        audit_logs                │   │
│ created_at                   │  ├──────────────────────────────────┤   │
│ published_at                 │  │ id (PK)                         │   │
└──────────────────────────────┘  │ action                          │   │
                                  │ resource_type                   │   │
┌──────────────────────────────┐  │ resource_id                     │   │
│      idempotency_keys        │  │ user_id                         │   │
├──────────────────────────────┤  │ details                         │   │
│ id (PK)                      │  │ correlation_id                  │   │
│ idempotency_key (UNIQUE)     │  │ created_at                      │   │
│ response_payload             │  └──────────────────────────────────┘   │
│ expires_at                   │                                        │
│ created_at                   │                                        │
└──────────────────────────────┘                                        │
```

## Tables

### `users`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `auth0_user_id` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | Auth0 user identifier (sub claim) |
| `name` | `VARCHAR(255)` | `NOT NULL` | Display name |
| `email` | `VARCHAR(255)` | `NOT NULL` | Email address |
| `role` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'CUSTOMER'` | CUSTOMER, ADMIN, SELLER, or SUPPORT |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_users_auth0_user_id` (auth0_user_id), `idx_users_email` (email)

**Relationships**: 1:N with `carts`, `orders`, `reviews`

---

### `products`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `name` | `VARCHAR(255)` | `NOT NULL` | Product name |
| `description` | `TEXT` | | Product description |
| `price` | `DECIMAL(10,2)` | `NOT NULL, CHECK (price > 0)` | Unit price |
| `stock_quantity` | `INTEGER` | `NOT NULL, DEFAULT 0, CHECK (stock_quantity >= 0)` | Available inventory |
| `category` | `VARCHAR(100)` | `NOT NULL` | Product category |
| `active` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Whether product is listed |
| `version` | `BIGINT` | `NOT NULL, DEFAULT 0` | Optimistic lock version |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW(), updatable=false` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_products_name` (name), `idx_products_category` (category), `idx_products_active` (active), `idx_products_price` (price)

**Check Constraints**: `chk_products_stock_non_negative` (stock_quantity >= 0), `chk_products_price_positive` (price > 0)

**Relationships**: 1:N with `cart_items`, `order_items`, `reviews`

---

### `carts`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `user_id` | `BIGINT` | `NOT NULL, REFERENCES users(id)` | Owner |
| `status` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'ACTIVE'` | ACTIVE, COMPLETED, or EXPIRED |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_carts_user_id` (user_id), `idx_carts_user_status` (user_id, status)

**Relationships**: N:1 with `users`, 1:N with `cart_items`

---

### `cart_items`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `cart_id` | `BIGINT` | `NOT NULL, REFERENCES carts(id) ON DELETE CASCADE` | Parent cart |
| `product_id` | `BIGINT` | `NOT NULL` | Product reference |
| `product_name` | `VARCHAR(255)` | `NOT NULL` | Denormalized product name |
| `quantity` | `INTEGER` | `NOT NULL, CHECK (quantity > 0)` | Quantity |
| `unit_price` | `DECIMAL(10,2)` | `NOT NULL, CHECK (unit_price > 0)` | Price at time of add |

**Indexes**: `idx_cart_items_cart_id` (cart_id), `idx_cart_items_product_id` (product_id)

**Check Constraints**: `chk_cart_items_quantity_positive`, `chk_cart_items_price_positive`

**Relationships**: N:1 with `carts` (CASCADE delete)

---

### `orders`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `user_id` | `BIGINT` | `NOT NULL, REFERENCES users(id)` | Customer |
| `total_amount` | `DECIMAL(10,2)` | `NOT NULL` | Order total |
| `status` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'CREATED'` | CREATED, PAYMENT_PENDING, PAYMENT_APPROVED, PROCESSING, SHIPPED, DELIVERED, CANCELLED, FAILED |
| `payment_status` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'PENDING'` | PENDING, APPROVED, DECLINED, CANCELLED, REFUNDED |
| `tracking_code` | `VARCHAR(100)` | | Unique tracking identifier |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_orders_user_id` (user_id), `idx_orders_status` (status), `idx_orders_user_status` (user_id, status)

**Relationships**: N:1 with `users`, 1:N with `order_items`, 1:1 with `payments`, 1:N with `reviews`

---

### `order_items`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `order_id` | `BIGINT` | `NOT NULL, REFERENCES orders(id) ON DELETE CASCADE` | Parent order |
| `product_id` | `BIGINT` | `NOT NULL` | Product reference |
| `product_name` | `VARCHAR(255)` | `NOT NULL` | Denormalized product name |
| `quantity` | `INTEGER` | `NOT NULL, CHECK (quantity > 0)` | Quantity |
| `unit_price` | `DECIMAL(10,2)` | `NOT NULL, CHECK (unit_price > 0)` | Price at time of purchase |

**Indexes**: `idx_order_items_order_id` (order_id), `idx_order_items_product_id` (product_id)

**Check Constraints**: `chk_order_items_quantity_positive`, `chk_order_items_price_positive`

**Relationships**: N:1 with `orders` (CASCADE delete)

---

### `payments`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `order_id` | `BIGINT` | `NOT NULL, REFERENCES orders(id)` | Associated order |
| `method` | `VARCHAR(50)` | `NOT NULL` | CREDIT_CARD, DEBIT_CARD, PIX, PAYPAL, BANK_SLIP |
| `status` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'PENDING'` | PENDING, APPROVED, DECLINED, CANCELLED, REFUNDED |
| `provider_transaction_id` | `VARCHAR(255)` | | External payment provider transaction ID |
| `amount` | `DECIMAL(10,2)` | `NOT NULL` | Payment amount |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_payments_order_id` (order_id), `idx_payments_provider_tx` (provider_transaction_id)

**Relationships**: N:1 with `orders`

---

### `reviews`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `user_id` | `BIGINT` | `NOT NULL, REFERENCES users(id)` | Reviewer |
| `product_id` | `BIGINT` | `NOT NULL, REFERENCES products(id)` | Reviewed product |
| `order_id` | `BIGINT` | `NOT NULL, REFERENCES orders(id)` | Purchase order |
| `rating` | `INTEGER` | `NOT NULL, CHECK (rating >= 1 AND rating <= 5)` | 1-5 star rating |
| `comment` | `TEXT` | | Review text |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row last update timestamp |

**Indexes**: `idx_reviews_product_id` (product_id), `idx_reviews_user_id` (user_id), `idx_reviews_user_product_order` (UNIQUE on user_id, product_id, order_id)

**Relationships**: N:1 with `users`, N:1 with `products`, N:1 with `orders`. The unique index ensures one review per user per product per order.

---

### `outbox_events`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `event_id` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | Unique event identifier |
| `event_type` | `VARCHAR(100)` | `NOT NULL` | Event type name |
| `aggregate_id` | `VARCHAR(100)` | | Aggregate root ID |
| `correlation_id` | `VARCHAR(255)` | | Correlation ID for distributed tracing |
| `payload` | `TEXT` | `NOT NULL` | Serialized JSON event payload |
| `topic` | `VARCHAR(255)` | `NOT NULL` | Target Kafka topic |
| `version` | `INTEGER` | `NOT NULL, DEFAULT 1` | Event schema version |
| `published` | `BOOLEAN` | `NOT NULL, DEFAULT FALSE` | Whether published to Kafka |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | Row creation timestamp |
| `published_at` | `TIMESTAMPTZ` | | When published to Kafka |

**Indexes**: `idx_outbox_events_published` (published), `idx_outbox_events_created` (created_at), `idx_outbox_events_event_id` (event_id)

---

### `processed_events`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `event_id` | `VARCHAR(255)` | `NOT NULL` | Event identifier |
| `consumer_group` | `VARCHAR(255)` | `NOT NULL` | Consumer group name |
| `processed_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | When processed |

**Unique Constraint**: `UNIQUE(event_id, consumer_group)` — prevents duplicate processing

**Indexes**: `idx_processed_events_event_id` (event_id)

---

### `audit_logs`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `action` | `VARCHAR(100)` | `NOT NULL` | Action name (CHECKOUT, CANCEL, etc.) |
| `resource_type` | `VARCHAR(100)` | `NOT NULL` | Resource type (ORDER, PAYMENT, etc.) |
| `resource_id` | `BIGINT` | | Resource identifier |
| `user_id` | `BIGINT` | | Acting user |
| `details` | `TEXT` | | Action details |
| `correlation_id` | `VARCHAR(255)` | | Correlation ID |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | When logged |

**Indexes**: `idx_audit_logs_action` (action), `idx_audit_logs_resource` (resource_type, resource_id), `idx_audit_logs_user` (user_id), `idx_audit_logs_created` (created_at)

---

### `idempotency_keys`

| Column | Type | Constraints | Description |
|--------|------|-------------|-------------|
| `id` | `BIGSERIAL` | `PRIMARY KEY` | Auto-increment identifier |
| `idempotency_key` | `VARCHAR(512)` | `NOT NULL, UNIQUE` | Client-provided idempotency key |
| `response_payload` | `TEXT` | | Cached response for replay |
| `expires_at` | `TIMESTAMPTZ` | `NOT NULL` | Key expiration timestamp |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL, DEFAULT NOW()` | When created |

**Indexes**: `idx_idempotency_keys_key` (idempotency_key), `idx_idempotency_keys_expires` (expires_at)

## Indexing Strategy

| Table | Index | Type | Purpose |
|-------|-------|------|---------|
| `users` | `auth0_user_id` | UNIQUE B-tree | Auth0 OIDC subject lookup |
| `users` | `email` | B-tree | User lookup by email |
| `products` | `name` | B-tree | Product search by name |
| `products` | `category` | B-tree | Category filtering |
| `products` | `active` | B-tree | Active product listing |
| `products` | `price` | B-tree | Price range filtering |
| `carts` | `user_id` | B-tree | User's cart lookup |
| `carts` | `user_id, status` | Composite B-tree | Active cart lookup |
| `cart_items` | `cart_id` | B-tree | Cart items by cart |
| `cart_items` | `product_id` | B-tree | Product in carts |
| `orders` | `user_id` | B-tree | User's orders |
| `orders` | `status` | B-tree | Status-based queries |
| `orders` | `user_id, status` | Composite B-tree | User's orders by status |
| `order_items` | `order_id` | B-tree | Items in order |
| `order_items` | `product_id` | B-tree | Product in orders |
| `payments` | `order_id` | B-tree | Payment by order |
| `payments` | `provider_transaction_id` | B-tree | External reconciliation |
| `reviews` | `product_id` | B-tree | Product reviews (most used) |
| `reviews` | `user_id` | B-tree | User's reviews |
| `reviews` | `user_id, product_id, order_id` | UNIQUE composite | Duplicate prevention |
| `outbox_events` | `published` | B-tree | Unpublished event polling |
| `outbox_events` | `created_at` | B-tree | Time-based cleanup |
| `outbox_events` | `event_id` | B-tree | Event dedup lookup |
| `processed_events` | `event_id` | B-tree | Dedup lookup |
| `audit_logs` | `action` | B-tree | Action-based queries |
| `audit_logs` | `resource_type, resource_id` | Composite B-tree | Resource audit trail |
| `audit_logs` | `user_id` | B-tree | User audit trail |
| `audit_logs` | `created_at` | B-tree | Time-range queries |
| `idempotency_keys` | `idempotency_key` | UNIQUE B-tree | Key lookup |
| `idempotency_keys` | `expires_at` | B-tree | Expired key cleanup |

## Optimistic Locking

### Mechanism

Optimistic locking via JPA `@Version` annotation is used on the `Product` entity:

```java
@Entity
@Table(name = "products")
public class ProductEntity {
    @Version
    @Column(nullable = false)
    private long version;
}
```

### How It Works

1. **Read**: When a product is read, its `version` field is loaded (e.g., `version = 5`)
2. **Modify**: Business logic modifies the product (e.g., `decrementStock()`)
3. **Update**: The UPDATE SQL includes `WHERE version = 5`:
   ```sql
   UPDATE products SET stock_quantity = ?, version = 6 WHERE id = ? AND version = 5
   ```
4. **Conflict**: If another transaction already updated the row, `version` is now `6`, so the UPDATE affects zero rows, and JPA throws `OptimisticLockException`

### When Optimistic Locking Is Sufficient

- Product price updates (low contention — admin changes infrequently)
- Product name, description, category updates
- User profile updates
- Cart operations (single-user access patterns)

### Retry Strategy

When an `OptimisticLockException` occurs during checkout (e.g., stock decrement), the application should retry the entire operation. The `IdempotencyStore` prevents duplicate orders on retry.

## When Pessimistic Locking Is Needed

Pessimistic locking (`SELECT ... FOR UPDATE`) should be used when:

1. **High-contention stock operations**: When many users simultaneously purchase the same product (flash sale, limited inventory)
2. **Inventory reconciliation**: When reading stock and immediately decrementing in separate SELECT/UPDATE statements
3. **Critical financial operations**: Payment processing where concurrent modifications cannot be tolerated

### Inventory Lock Port

The `InventoryLockPort` interface (`application/port/out/InventoryLockPort.java`) defines pessimistic locking operations:

```java
public interface InventoryLockPort {
    Product lockAndGetProduct(Long productId);
    void releaseLock(Long productId);
}
```

Future implementations can use:
- `@Lock(LockModeType.PESSIMISTIC_WRITE)` on repository methods
- `SELECT ... FOR UPDATE NOWAIT` to avoid deadlocks
- Distributed locks via Redis (Redisson) for multi-instance deployments

## Transaction Isolation Strategy

### Default: READ_COMMITTED

PostgreSQL's default `READ_COMMITTED` isolation level is used. This prevents dirty reads while allowing:
- **Non-repeatable reads**: Acceptable — data is read fresh on each query within a transaction
- **Phantom reads**: Acceptable — aggregate counts may shift in long-running reports

### When to Use REPEATABLE_READ

- **Price calculation**: When computing order totals with multiple discount rules
- **Inventory allocation**: When a transaction must see a consistent snapshot of stock across multiple products
- **Report generation**: When admin reports need a point-in-time snapshot

### When to Use SERIALIZABLE

- **Financial reconciliation**: When absolute consistency between order, payment, and inventory is required
- But: performance impact is significant; prefer application-level compensating transactions

### Configuration

```yaml
spring:
  jpa:
    properties:
      hibernate:
        jdbc:
          batch_size: 50
          order_inserts: true
          order_updates: true
```

## Migration Rules

### Flyway Migration

1. **Naming convention**: `V{version}__{description}.sql` (e.g., `V1__create_users_table.sql`)
2. **Immutability**: Once applied, migrations must never be modified. Create a new migration for changes.
3. **Checksums**: Flyway checksums each migration to detect tampering
4. **Baseline**: `baseline-on-migrate: true` allows integration with existing databases

### Current Migrations

| Migration | Description |
|-----------|-------------|
| `V1` | Create users table |
| `V2` | Create products table |
| `V3` | Create carts and cart_items tables |
| `V4` | Create orders and order_items tables |
| `V5` | Create payments table |
| `V6` | Create reviews table |
| `V7` | Create outbox_events table |
| `V8` | Create processed_events table |
| `V9` | Create audit_logs table |
| `V10` | Create idempotency_keys table |
| `V11` | Add check constraints (stock >= 0, price > 0, etc.) |

### Migration Best Practices

1. **One change per migration**: Each migration should add/alter one logical unit
2. **Never delete columns**: Mark as deprecated, then remove in a future migration
3. **Test rollbacks**: Write `V{version}__{description}.sql` with `-- UNDO` comments for rollback scripts
4. **Backward compatibility**: Migrations must not break running application instances
5. **Perform for large tables**: Add indexes with `CONCURRENTLY` in production
6. **Default values**: Always specify `DEFAULT` values for new columns on existing tables
