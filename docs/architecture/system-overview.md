# System Overview: Ecommerce Platform

## Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────┐
│                      PRESENTATION LAYER                              │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐  │
│  │ Product  │ │  Cart    │ │ Checkout │ │  Order   │ │ Payment  │  │
│  │Controller│ │Controller│ │Controller│ │Controller│ │Controller│  │
│  └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘ └────┬─────┘  │
│       └────────────┴──────┬─────┴────────────┴────────────┘         │
│                           │ GlobalExceptionHandler                  │
│                           │ CorrelationIdFilter                      │
│                           │ RateLimitingInterceptor                  │
└───────────────────────────┼─────────────────────────────────────────┘
                            │
┌───────────────────────────┼─────────────────────────────────────────┐
│                  APPLICATION LAYER                                   │
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐  │
│  │  User    │ │ Product  │ │   Cart   │ │  Order   │ │ Payment  │  │
│  │ Service  │ │ Service  │ │ Service  │ │ Service  │ │ Service  │  │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘ └──────────┘  │
│                           │                                          │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Ports (In/Out)                                                 │  │
│  │  EventPublisher  IdempotencyStore  CurrentUserPort  AuditLogger │  │
│  │  InventoryLockPort                                             │  │
│  └────────────────────────────────────────────────────────────────┘  │
└───────────────────────────┼─────────────────────────────────────────┘
                            │
┌───────────────────────────┼─────────────────────────────────────────┐
│                    DOMAIN LAYER                                      │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Entities: User, Product, Cart, CartItem, Order, OrderItem,     │  │
│  │           Payment, Review                                       │  │
│  │ Enums: UserRole, OrderStatus, PaymentStatus, PaymentMethod,    │  │
│  │        CartStatus                                               │  │
│  └────────────────────────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Domain Events: DomainEvent, OrderCreatedDomainEvent,           │  │
│  │                OrderCancelledDomainEvent                        │  │
│  └────────────────────────────────────────────────────────────────┘  │
│  ┌────────────────────────────────────────────────────────────────┐  │
│  │ Specifications: ProductSpecification                           │  │
│  │ Repositories (interfaces): UserRepository, ProductRepository,  │  │
│  │   CartRepository, OrderRepository, PaymentRepository,          │  │
│  │   ReviewRepository                                              │  │
│  │ Exceptions: InsufficientStockException, DuplicateCheckout, ... │  │
│  └────────────────────────────────────────────────────────────────┘  │
└───────────────────────────┼─────────────────────────────────────────┘
                            │
┌───────────────────────────┼─────────────────────────────────────────┐
│                  INFRASTRUCTURE LAYER                                │
│  ┌────────────────────┐ ┌────────────────────┐ ┌─────────────────┐  │
│  │  Persistence       │ │  Security          │ │  Kafka          │  │
│  │  ┌──────────────┐  │ │  ┌──────────────┐  │ │  ┌───────────┐  │  │
│  │  │ JPA Entities │  │ │  │SecurityConfig│  │ │  │ Producers │  │  │
│  │  │ Repositories │  │ │  │JwtConverter  │  │ │  │ Consumers │  │  │
│  │  │ EntityMapper │  │ │  │AudValidator  │  │ │  │ DLQ Handler│  │  │
│  │  │ Flyway Migr. │  │ │  │CurrUserProv. │  │ │  │ Topics    │  │  │
│  │  └──────────────┘  │ │  └──────────────┘  │ │  └───────────┘  │  │
│  └────────────────────┘ └────────────────────┘ └─────────────────┘  │
│  ┌────────────────────┐ ┌────────────────────┐ ┌─────────────────┐  │
│  │  Payment           │ │  Outbox            │ │  Redis Cache    │  │
│  │  ┌──────────────┐  │ │  ┌──────────────┐  │ │  ┌───────────┐  │  │
│  │  │ Factory      │  │ │  │OutboxService │  │ │  │CartCache  │  │  │
│  │  │ Strategies   │  │ │  │              │  │ │  │           │  │  │
│  │  └──────────────┘  │ │  └──────────────┘  │ │  └───────────┘  │  │
│  └────────────────────┘ └────────────────────┘ └─────────────────┘  │
│  ┌────────────────────┐ ┌────────────────────┐ ┌─────────────────┐  │
│  │  CorrelationId     │ │  Rate Limiting     │ │  Audit          │  │
│  │  Filter            │ │  (Bucket4j)        │ │  DatabaseAudit  │  │
│  └────────────────────┘ └────────────────────┘ └─────────────────┘  │
└──────────────────────────────────────────────────────────────────────┘
```

## Layer Responsibilities

### 1. Domain Layer (`com.example.ecommerce.domain`)

The innermost layer with zero external dependencies. Contains:

- **Entities**: Rich domain models with behavior (not anemic). Each entity encapsulates business rules and invariants.
  - `Product.decrementStock()` validates and decrements inventory
  - `Order.approvePayment()` enforces state machine transitions
  - `Cart.addItem()` validates product availability
  - `Payment.refund()` only allows refund of approved payments
- **Value Objects**: Enums like `OrderStatus`, `PaymentStatus`, `PaymentMethod`, `UserRole`, `CartStatus`
- **Domain Events**: `OrderCreatedDomainEvent`, `OrderCancelledDomainEvent` — raised when aggregate state changes
- **Repository Interfaces**: Define contracts for data access without any implementation detail
- **Specification Pattern**: `ProductSpecification` with composable predicates for dynamic query building
- **Domain Exceptions**: `InsufficientStockException`, `DuplicateCheckoutException`, `OrderNotFoundException`, etc.

**Rules**:
- No Spring annotations (no `@Entity`, `@Service`, etc.)
- No framework dependencies
- No knowledge of databases, message brokers, or external services
- Pure Java with business logic only

### 2. Application Layer (`com.example.ecommerce.application`)

Orchestrates domain objects to fulfill use cases. Depends only on the domain layer.

- **Services**: `OrderService`, `CartService`, `ProductService`, `PaymentService`, `ReviewService`, `UserService`
  - Coordinate repository calls, domain logic, and port invocations
  - Annotated with `@Transactional` for transaction boundaries
  - Handle cross-cutting concerns like idempotency checks
- **Ports (Out)**: Interfaces that the infrastructure must implement
  - `EventPublisher` — publishes domain events to message broker
  - `IdempotencyStore` — stores idempotency keys for duplicate detection
  - `CurrentUserPort` — provides current authenticated user
  - `AuditLogger` — persists audit log entries
  - `InventoryLockPort` — pessimistic locking for stock operations
- **DTOs**: Request/response objects for data transfer between layers
- **Use Cases**: Placeholder directory for future CQRS command/query separation

### 3. Infrastructure Layer (`com.example.ecommerce.infrastructure`)

Implements the ports defined in the application layer. Contains all technical concerns.

- **Persistence**: JPA entities (`ProductEntity`, `UserEntity`, etc.), Spring Data repositories, Flyway migrations, `EntityMapper` for domain/infrastructure conversion
- **Security**: Auth0 JWT validation, `SecurityConfig` with OAuth2 resource server, CORS, audience validation
- **Kafka**: Event producers/consumers, topic configuration, dead-letter handling, JSON serialization
- **Outbox**: Transactional outbox pattern for reliable event publication
- **Idempotency**: JDBC-backed idempotency key store
- **Payment**: Strategy pattern implementations (`CreditCardPaymentStrategy`, `PayPalPaymentStrategy`, `PixPaymentStrategy`) and `PaymentStrategyFactory`
- **Audit**: `DatabaseAuditLogger` persists audit logs to PostgreSQL
- **Cache**: Redis-backed `CartCacheService` for cart caching
- **Rate Limiting**: Bucket4j-based interceptor with per-IP token buckets
- **Correlation**: `CorrelationIdFilter` for distributed tracing

### 4. Presentation Layer (`com.example.ecommerce.presentation`)

Handles HTTP concerns. The outermost layer.

- **Controllers**: `ProductController`, `CartController`, `CheckoutController`, `OrderController`, `PaymentController`, `ReviewController`, `UserController`
- **Advice**: `GlobalExceptionHandler` with `@RestControllerAdvice` for consistent error responses
- **DTOs**: Request validation via `jakarta.validation`

## Domain Model — Entity Relationships

```
┌──────────┐       ┌──────────────┐       ┌───────────┐
│   User   │1────N│     Cart     │1────N│ CartItem  │
└──────────┘       └──────────────┘       └───────────┘
     │
     │1              ┌──────────────┐       ┌───────────┐
     └────────────N│    Order     │1────N│ OrderItem │
                    └──────┬───────┘       └───────────┘
                           │1
                           │
                    ┌──────┴───────┐
                    │   Payment    │
                    └──────────────┘
     ┌──────────┐       ┌───────────┐
     │ Product  │1────N│  Review   │
     └──────────┘       └───────────┘
          │1
          │N
     ┌──────────┐
     │ OrderItem│
     └──────────┘
```

### Relationship Details

| Entity | Relationship | Target | Description |
|--------|-------------|--------|-------------|
| User | 1:N | Cart | A user has one active cart (business rule) |
| User | 1:N | Order | A user can place multiple orders |
| User | 1:N | Review | A user can write many reviews |
| Cart | 1:N | CartItem | A cart contains many line items |
| Cart | 1:N | Order | A completed cart can become one order |
| Order | 1:N | OrderItem | An order contains many line items |
| Order | 1:1 | Payment | Each order has one payment attempt |
| Product | 1:N | CartItem | A product can appear in many carts |
| Product | 1:N | OrderItem | A product can appear in many orders |
| Product | 1:N | Review | A product can have many reviews |
| Order | 1:N | Review | A review is tied to a specific order |

### Order State Machine

```
        ┌──────────┐
        │  CREATED  │
        └─────┬─────┘
              │
     ┌────────┴────────┐
     │ PAYMENT_PENDING  │
     └────────┬─────────┘
              │
     ┌────────┴─────────┐
     │ PAYMENT_APPROVED  │◄────┐
     └────────┬──────────┘     │
              │                │
       ┌──────┴──────┐         │
       │  PROCESSING  │         │
       └──────┬───────┘         │
              │                │
        ┌─────┴─────┐          │
        │  SHIPPED   │          │
        └─────┬──────┘          │
              │                │
       ┌──────┴──────┐         │
       │  DELIVERED   │         │
       └──────────────┘         │
                                │
        ┌───────────┐           │
        │ CANCELLED  ├──────────┘
        └───────────┘  (only from CREATED, PAYMENT_PENDING,
                        PAYMENT_APPROVED, PROCESSING)
        
        ┌────────┐
        │ FAILED │  (when payment declined)
        └────────┘
```

## Design Patterns Used

### Repository Pattern
Domain interfaces (`ProductRepository`, `OrderRepository`, etc.) define data access contracts. Infrastructure implements them with Spring Data JPA (`SpringDataProductRepository`), and concrete implementations (`ProductRepositoryImpl`) delegate to Spring Data while using `EntityMapper` for domain/infrastructure type conversion.

### Service Layer Pattern
`Application services` (`OrderService`, `CartService`, etc.) encapsulate use case orchestration. Domain services are in the `domain.service` package for business logic that spans multiple entities.

### Factory Pattern
`PaymentStrategyFactory` (`infrastructure/payment/factory/PaymentStrategyFactory.java`) uses an `EnumMap<PaymentMethod, PaymentStrategy>` to provide the correct strategy at runtime. The factory collects all `PaymentStrategy` beans via constructor injection, maps them by their `getSupportedMethod()`, and provides a clean lookup.

### Strategy Pattern
`PaymentStrategy` interface with implementations: `CreditCardPaymentStrategy`, `PayPalPaymentStrategy`, `PixPaymentStrategy`. Each encapsulates a different payment processing algorithm. The interface defines `process(Payment)` and `refund(Payment)` methods.

### Saga Pattern (Choreography-based)
Order fulfillment follows a choreographed saga:
1. **Order Service**: Creates order, publishes `OrderCreatedEvent`
2. **Payment Service**: Consumes event, processes payment, publishes `PaymentApprovedEvent` or `PaymentDeclinedEvent`
3. **Inventory Service**: On payment approval, reserves stock, publishes `InventoryReservedEvent` or `InventoryFailedEvent`
4. **Notification Service**: Sends confirmation on success

Each service publishes events that other services consume, with compensating actions (e.g., stock restoration on cancel).

### Builder Pattern
`ProductSpecification` uses a fluent builder-style API: `new ProductSpecification().withCategory("electronics").withMinPrice(BigDecimal.TEN).withActive(true)`. Each `with*` method returns `this` for method chaining.

### Specification Pattern
`ProductSpecification` composes `Predicate<Product>` predicates for in-memory filtering. Can be extended to generate JPA Criteria queries or Query DSL predicates. Supports filtering by name, category, price range, and active status with logical AND composition.

### Outbox Pattern
Transactional outbox ensures reliable event publication. When a domain event is published:
1. An `OutboxEventEntity` is saved in the same database transaction as the business operation
2. A scheduled `KafkaOutboxPublisher` polls for unpublished events and publishes them to Kafka
3. After successful publication, the outbox entry is marked as published

This guarantees exactly-once delivery semantics when combined with consumer-side deduplication.

### Idempotency Pattern
Checkout operations are protected by idempotency keys:
1. Client sends an `idempotencyKey` in the `CheckoutRequest`
2. `OrderService.checkout()` checks `IdempotencyStore.exists(key)` and rejects duplicates with `DuplicateCheckoutException`
3. The store uses a `JdbcIdempotencyStore` backed by the `idempotency_keys` table
4. Keys have a configurable TTL (default 24 hours) via `ecommerce.idempotency.ttl-hours`

### Repository Pattern (Data Mapper)
Domain models are pure POJOs. JPA `@Entity` classes (`UserEntity`, `ProductEntity`, etc.) are separate persistence models. `EntityMapper` converts between domain and JPA entities, providing full decoupling between the domain model and the database schema.

## Dependency Direction Rules

```
┌───────────────────┐
│ Presentation      │  Depends on: Application (services, DTOs)
└─────────┬─────────┘
          │ depends on
          ▼
┌───────────────────┐
│ Application       │  Depends on: Domain (entities, repos, events)
└─────────┬─────────┘
          │ depends on
          ▼
┌───────────────────┐
│ Domain            │  Depends on: Nothing (pure Java)
└───────────────────┘

INFRASTRUCTURE ──────► implements ports defined in Application/Domain
     │                    |
     ▼                    ▼
  External           Depends on: Domain (entities), Application (ports)
  Services
```

**Strict rules**:
- Presentation must never depend on Infrastructure directly
- Application must never depend on Infrastructure directly
- Domain must never depend on Application or Infrastructure
- Infrastructure implements Application port interfaces
- All cross-layer communication goes through interfaces (ports)

## Transaction Boundaries

- `@Transactional(readOnly = true)` on service-level query methods
- `@Transactional` on write operations (checkout, cancel order, add to cart)
- Transaction starts at the service layer and spans the entire use case
- Outbox events are persisted in the same transaction as the business operation
- Kafka consumer operations are `@Transactional` and mark events as processed atomically
- HikariCP connection pool: max 20 connections, minimum 5 idle, 30s max lifetime

## Error Handling Strategy

### Exception Hierarchy
- **Domain exceptions**: `InsufficientStockException`, `DuplicateCheckoutException`, `OrderNotFoundException`, `ProductNotFoundException`, `UserNotFoundException`, `CartNotFoundException`, `PaymentNotFoundException`, `ReviewValidationException`, `UnauthorizedException`
- Each domain exception carries relevant context (product ID, available/requested quantities, etc.)

### Global Exception Handler (`GlobalExceptionHandler`)
- Consistent JSON error response structure:
```json
{
  "code": "INSUFFICIENT_STOCK",
  "message": "Insufficient stock for product 42: available=3, requested=10",
  "details": null,
  "timestamp": "2025-01-15T10:30:00Z"
}
```
- HTTP status mapping:
  - `400 BAD_REQUEST`: Validation errors, illegal arguments
  - `404 NOT_FOUND`: Entity not found
  - `409 CONFLICT`: Insufficient stock, duplicate requests, state conflicts
  - `403 FORBIDDEN`: Unauthorized access, access denied
  - `500 INTERNAL_SERVER_ERROR`: Unexpected errors (logged at ERROR level)

### Correlation IDs
Every request gets a `X-Correlation-Id` header (either from client or auto-generated) for distributed tracing across services and log correlation.
