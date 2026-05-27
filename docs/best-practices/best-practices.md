# Best Practices

## Java Best Practices

### Language Features (Java 21)

1. **Records for DTOs**: Use Java records for immutable data carriers. Example from the codebase:
   ```java
   public record CheckoutResponse(Long orderId, String status, BigDecimal totalAmount, String trackingCode) {}
   public record ProductResponse(Long id, String name, BigDecimal price, Integer stockQuantity, String category, boolean active) {}
   ```

2. **Pattern Matching for `instanceof`**: Use the modern pattern matching form:
   ```java
   if (!(o instanceof User user)) return false;  // not `User user = (User) o`
   ```

3. **Text Blocks**: SQL in Flyway migrations is plain SQL; use text blocks for multi-line strings in Java:
   ```java
   String sql = """
       SELECT * FROM products
       WHERE active = true AND category = ?
       ORDER BY name
       """;
   ```

4. **Switch Expressions**: Use arrow syntax with no fall-through:
   ```java
   private String resolveTopic(String eventType) {
       return switch (eventType) {
           case "ORDER_CREATED" -> KafkaTopics.ORDER_CREATED;
           case "ORDER_CANCELLED" -> KafkaTopics.ORDER_CANCELLED;
           default -> throw new IllegalArgumentException("Unknown event type: " + eventType);
       };
   }
   ```

5. **Sealed Classes / Interfaces**: `BaseEvent` uses `@JsonSubTypes` for polymorphism. For domain events, consider sealed interfaces.

### Error Handling

- **Domain exceptions are unchecked** (extend `RuntimeException`) — simplifies service layer code
- **Exception carries context**: `InsufficientStockException` holds `productId`, `available`, `requested`
- **No checked exceptions in service layer** — wrap infrastructure exceptions in runtime exceptions
- **Never swallow exceptions** — always log or rethrow
- **Use `Optional`** for return types that may be empty (repository `findById`)

### Code Organization

- **One class per file** (no nested public classes except records)
- **Constructor injection** over field injection — enables immutability and testability
- **`final` fields** for injected dependencies — prevents reassignment
- **No business logic in controllers** — delegate to services

## Spring Boot Best Practices

### Project Configuration

1. **`spring.jpa.open-in-view: false`** — prevents lazy loading in views (OSIV anti-pattern). Forces explicit eager fetching or `@Transactional` boundaries.

2. **`spring.jpa.hibernate.ddl-auto: validate`** — never auto-create schemas in production. Flyway manages schema versions.

3. **Virtual threads**: `spring.threads.virtual.enabled: true` — Java 21 virtual threads for better throughput on I/O-bound operations.

4. **HikariCP tuning**:
   ```yaml
   spring.datasource.hikari:
     maximum-pool-size: 20
     minimum-idle: 5
     idle-timeout: 300000     # 5 min
     connection-timeout: 20000 # 20 sec
     max-lifetime: 600000      # 10 min
   ```

### Transaction Management

- `@Transactional(readOnly = true)` on all query methods at the service level
- `@Transactional` on write operations — full read-write transaction
- Transaction starts at service layer, ends at return (one transaction per use case)
- Batch operations: `hibernate.jdbc.batch_size: 50`, `order_inserts: true`, `order_updates: true`

### Asynchronous Processing

- `@EnableAsync` on `@SpringBootApplication` class
- Use `@Async` for fire-and-forget operations (notifications, non-critical processing)
- For critical async processing, use Kafka (reliable, persistent)

### Actuator Configuration

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics,prometheus
  endpoint:
    health:
      probes:
        enabled: true    # liveness + readiness endpoints
```

Only expose health, info, metrics, and Prometheus endpoints. Never expose `env`, `configprops`, or `shutdown` in production.

### Logging Configuration

```yaml
logging:
  level:
    com.example.ecommerce: INFO    # app-level
    org.springframework.security: WARN  # reduce noise
    org.springframework.kafka: WARN
  pattern:
    console: "%d{yyyy-MM-dd HH:mm:ss.SSS} [%thread] [%X{correlationId}] %-5level %logger{36} - %msg%n"
  file:
    name: logs/ecommerce-platform.log
    max-size: 100MB
    max-history: 30
```

Include `%X{correlationId}` in log pattern for distributed tracing via MDC.

### Profile Management

- **Default** (`application.yml`): Production settings with Docker Compose defaults
- **Dev** (`application-dev.yml`): Localhost infrastructure, DEBUG logging, rate limiting disabled
- **K8s** (activated by ConfigMap): Kubernetes-specific overrides

Activate k8s profile: `SPRING_PROFILES_ACTIVE=k8s` in ConfigMap.

## REST API Best Practices

### URL Conventions

- **Versioned**: `/api/v1/` prefix for all endpoints
- **Resource-oriented**: `/api/v1/products`, `/api/v1/orders`, `/api/v1/cart`
- **Nouns over verbs**: `/api/v1/checkout` (exception for business operations)
- **Plural nouns**: `/api/v1/products` not `/api/v1/product`
- **Kebab-case**: `tracking-code` not `trackingCode` in URLs (but use camelCase in JSON)

### HTTP Methods

| Method | Usage | Idempotent | Safe |
|--------|-------|------------|------|
| `GET` | Read resources | Yes | Yes |
| `POST` | Create (or process) | No | No |
| `PUT` | Full update / replace | Yes | No |
| `PATCH` | Partial update | Yes | No |
| `DELETE` | Remove resource | Yes | No |

### Status Codes

| Code | Usage |
|------|-------|
| `200 OK` | Successful GET, PUT, PATCH |
| `201 Created` | Successful POST (resource created) |
| `204 No Content` | Successful DELETE |
| `400 Bad Request` | Validation error, malformed request |
| `401 Unauthorized` | Missing or invalid authentication |
| `403 Forbidden` | Authenticated but insufficient permissions |
| `404 Not Found` | Resource does not exist |
| `409 Conflict` | State conflict (duplicate, insufficient stock) |
| `429 Too Many Requests` | Rate limit exceeded |
| `500 Internal Server Error` | Unexpected server error |

### Error Response Format

```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Insufficient stock for product 42: available=3, requested=10",
  "details": null,
  "timestamp": "2025-01-15T10:30:00Z"
}
```

Consistent format via `GlobalExceptionHandler` (`@RestControllerAdvice`).

### Headers

- `X-Correlation-Id`: Request tracing (auto-generated if not provided)
- `X-RateLimit-Remaining`: Remaining requests in current window
- `X-RateLimit-Retry-After`: Seconds until rate limit resets
- `Content-Type: application/json`: All requests/responses

### Pagination, Filtering, and Sorting

Not yet implemented — planned for future sprints. Pattern:
- Pagination: `?page=0&size=20&sort=name,asc`
- Filtering: `?category=electronics&minPrice=10&maxPrice=100`
- Implemented via Spring Data's `Pageable` and `Specification`

## Secure Coding Best Practices

### Input Validation

- **Whitelist over blacklist**: Validate acceptable values, not unacceptable ones
- **Jakarta Bean Validation**: `@NotBlank`, `@Positive`, `@Email`, `@Size` on all DTOs
- **HTML sanitization**: `Review.sanitizeComment()` strips HTML tags:
  ```java
  private String sanitizeComment(String comment) {
      if (comment == null) return null;
      return comment.replaceAll("<[^>]*>", "").trim();
  }
  ```
- **Never trust client data**: Validate everything server-side regardless of client validation

### Output Encoding

- JSON serialization via Jackson (safe against XSS in JSON context)
- Never return raw HTML from API endpoints
- Content-Type headers always specify charset: `application/json;charset=UTF-8`

### Authentication and Authorization

- **Stateless**: No HTTP session, JWT token in `Authorization: Bearer` header
- **Least privilege**: Grant minimum required permissions
- **Resource ownership**: Verify `order.isOwnedBy(userId)` before returning data
- **Defense in depth**: Method security + URL security + business logic checks

### Secrets Management

- **Never hardcode secrets**: Use environment variables, ConfigMaps, or Secrets
- **Separate config from code**: `application.yml` has `${VAR:default}` placeholders
- **`.env.example`** in version control documents required variables without real values
- **Kubernetes Secrets** for production — base64 is not encryption (enable etcd encryption at rest)

## Kafka Best Practices

### Producer Configuration

- **Idempotence enabled** (`enable.idempotence: true`): Prevents duplicate messages on network retries
- **Acks all** (`acks: all`): Wait for all in-sync replicas to acknowledge
- **Compression** (`compression.type: snappy`): Reduce network bandwidth (especially for JSON payloads)
- **Retries** (`retries: 3`): Handle transient broker failures
- **No request timeout shortening**: Use defaults unless latency issues

### Consumer Configuration

- **Manual commit** (`enable.auto.commit: false`): Application controls when offsets are committed
- **Read committed** (`isolation.level: read_committed`): Don't read uncommitted (possibly rolled-back) messages
- **Earliest reset** (`auto.offset.reset: earliest`): New consumer groups process all existing messages
- **Consumer group naming**: `ecommerce-{service}-group` for clear ownership

### Topic Naming Convention

```
{domain}.{action}
```

Examples: `order.created`, `payment.approved`, `inventory.reserved`, `notification.requested`

### Partition Strategy

- 3 partitions per topic for parallel consumption (adjust based on expected throughput)
- Messages with same key go to same partition (preserves order per entity)
- DLQ topics: 1 partition (low throughput, human intervention)

### Error Handling

- **Transactional outbox** ensures at-least-once delivery
- **Consumer-side dedup** (`processed_events` table) provides exactly-once processing semantics
- **Dead-letter topics** capture unprocessable messages for manual review
- **DLQ handler** logs at ERROR level for alerting

## Database Best Practices

### Schema Design

- **`BIGSERIAL`** for primary keys (64-bit, sufficient for high-volume ecommerce)
- **`TIMESTAMP WITH TIME ZONE`** for all timestamps (stores UTC, converts on display)
- **`DECIMAL(10,2)`** for monetary values (never use `float` or `double` for money)
- **Check constraints** enforce data integrity at database level (e.g., `stock_quantity >= 0`, `price > 0`)
- **Foreign keys** with `REFERENCES` maintain referential integrity
- **`ON DELETE CASCADE`** on child tables (`cart_items`, `order_items`)

### Indexing

- Index foreign keys (performance for JOINs)
- Index columns used in `WHERE` clauses and `ORDER BY`
- Composite indexes for multi-column queries (e.g., `idx_carts_user_status`)
- Unique indexes for deduplication (e.g., `idx_reviews_user_product_order`)
- Avoid over-indexing — each index slows down writes
- Monitor slow queries and add indexes based on actual query patterns

### Naming Conventions

| Element | Convention | Example |
|---------|-----------|---------|
| Tables | `snake_case`, plural | `order_items`, `audit_logs` |
| Columns | `snake_case` | `auth0_user_id`, `stock_quantity` |
| Primary keys | `id` | `id` |
| Foreign keys | `{table}_id` | `order_id`, `user_id` |
| Indexes | `idx_{table}_{column}` | `idx_orders_user_id` |
| Unique indexes | `idx_{table}_{col1}_{col2}` | `idx_reviews_user_product_order` |
| Check constraints | `chk_{table}_{rule}` | `chk_products_stock_non_negative` |

### Migration Rules

- **Immutable**: Never modify a committed migration
- **Versioned**: Always increment the version number
- **Tested**: Run migrations against a copy of production data
- **Reversible**: Write down-migration scripts for rollback (even if not always applied)
- **Atomic**: Each migration runs in a transaction (PostgreSQL DDL is transactional)
- **Concurrent**: Use `CREATE INDEX CONCURRENTLY` for large tables

## Kubernetes Best Practices

### Resource Management

- **Set requests and limits** on all containers. Never run without them.
- **Request**: Guaranteed minimum (scheduler uses this for placement). Set to steady-state usage.
- **Limit**: Hard cap (CPU throttled, memory OOM-killed). Set to burst/peak usage.
- **Ratio**: 2:1 limit-to-request ratio allows healthy burst without overcommit.

### Health Probes

- **Liveness**: Restarts deadlocked/unhealthy pods. Conservative thresholds (3 failures).
- **Readiness**: Removes pods from service during temporary unavailability. Fast checks.
- **Startup**: Protects slow-starting pods from premature liveness restarts. Generous thresholds.
- **Use different endpoints**: `/actuator/health/liveness`, `/actuator/health/readiness`, `/actuator/health`.

### Security

- **`runAsNonRoot: true`** prevents root execution
- **`allowPrivilegeEscalation: false`** prevents privilege escalation
- **`capabilities.drop: ["ALL"]`** removes all Linux capabilities
- **`readOnlyRootFilesystem: true`** (enabled when possible) prevents filesystem tampering
- **Secrets** referenced via `secretRef`, never baked into images

### Deployment Strategy

- **RollingUpdate** with `maxSurge: 1` and `maxUnavailable: 0` for zero-downtime
- **HPA** with asymmetric scaling (fast up, slow down) for traffic spikes
- **PodDisruptionBudget** with `minAvailable: 2` for voluntary disruptions (node maintenance)

### Resilience

- **Stateless application**: No local state — scalable horizontally
- **Graceful shutdown**: Spring Boot handles SIGTERM — completes in-flight requests
- **Retry with backoff**: Application-level retry for downstream dependency calls
- **Circuit breaker**: Future consideration — Resilience4j for payment provider fallback

## Logging and Observability Best Practices

### Structured Logging

Log pattern includes:
- `%d{ISO8601}` — timestamp
- `[%thread]` — thread name
- `[%X{correlationId}]` — correlation ID from MDC
- `%-5level` — log level
- `%logger{36}` — class name (shortened)
- `%msg%n` — message and newline

### Audit Logging

```java
auditLogger.log("CHECKOUT", "ORDER", order.getId(), userId,
        "Checkout completed. Total: " + totalAmount);
```

All state-changing operations (create, update, delete, cancel) are audited with:
- Action name, resource type, resource ID, user ID, details, correlation ID

### Metrics (Prometheus)

Actuator exposes at `/actuator/prometheus`:
- JVM metrics (heap, threads, GC)
- HikariCP connection pool metrics
- HTTP request metrics (count, duration, status)
- Spring integration metrics

Add custom metrics for business monitoring:
- Orders created per minute
- Checkout success/failure rate
- Payment processing duration
- Kafka consumer lag

### Distributed Tracing

- **Correlation IDs**: `CorrelationIdFilter` generates/propagates `X-Correlation-Id` header
- **MDC**: Correlation ID is available in all thread-local log output via `MDC.get("correlationId")`
- **Future**: Integrate Micrometer Tracing with Zipkin or Jaeger for full distributed tracing
- **Kafka**: Correlation IDs propagate through events for end-to-end tracing

### Monitoring Alerts (Recommended)

| Alert | Metric | Threshold |
|-------|--------|-----------|
| High error rate | HTTP 5xx count | > 1% of requests |
| High response time | P99 latency | > 2000ms |
| Kafka consumer lag | Consumer Lag | > 1000 messages |
| Database connection pool exhaustion | HikariCP active connections | > 80% of pool |
| Rate limiting | 429 count | > 1% of requests |
| Low disk space | Disk usage | > 85% |
| Pod restarts | kube_pod_status_phase | > 3 in 5 minutes |
