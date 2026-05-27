# E-Commerce Platform

![Java 21](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-231F20?logo=apachekafka&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-4169E1?logo=postgresql&logoColor=white)
![Redis](https://img.shields.io/badge/Redis-DC382D?logo=redis&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Kubernetes](https://img.shields.io/badge/Kubernetes-326CE5?logo=kubernetes&logoColor=white)
![Auth0](https://img.shields.io/badge/Auth0-EB5424?logo=auth0&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-C71A36?logo=apachemaven&logoColor=white)
![License MIT](https://img.shields.io/badge/License-MIT-yellow.svg)
![JUnit 5](https://img.shields.io/badge/JUnit%205-25A162?logo=junit5&logoColor=white)
![Testcontainers](https://img.shields.io/badge/Testcontainers-3C7DBF?logo=testcontainers&logoColor=white)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)
![Hibernate](https://img.shields.io/badge/Hibernate-59666C?logo=hibernate&logoColor=white)
![Spring Security](https://img.shields.io/badge/Spring%20Security-6DB33F?logo=springsecurity&logoColor=white)

Production-ready e-commerce platform built with Java 21, Spring Boot 3, Auth0, Kafka, Docker, and Kubernetes. Features clean architecture, secure coding practices, concurrency control, and comprehensive testing.


## Architecture

The project follows **Clean Architecture** with four layers:

- **Domain** — Core business logic, entities, value objects, and domain services
- **Application** — Use cases, DTOs, and port interfaces
- **Infrastructure** — Persistence, security, messaging, caching, and external integrations
- **Presentation** — REST controllers and exception handlers

Dependency rule: outer layers depend on inner layers. Domain has no external dependencies.

## Technologies

| Category | Technology |
|----------|-----------|
| Language | Java 21 |
| Framework | Spring Boot 3.x |
| Security | Spring Security, OAuth2 Resource Server, Auth0 |
| Database | PostgreSQL, Flyway, Spring Data JPA, Hibernate |
| Messaging | Apache Kafka, Spring Kafka |
| Cache | Redis |
| Testing | JUnit 5, Mockito, Testcontainers, Awaitility |
| Mapping | MapStruct |
| Validation | Bean Validation |
| Container | Docker, Docker Compose |
| Orchestration | Kubernetes |
| Observability | Spring Boot Actuator, Structured Logging |

## Design Patterns

- Repository Pattern — Data access abstraction
- Service Layer Pattern — Business logic encapsulation
- Factory Pattern — Payment strategy creation
- Strategy Pattern — Payment method processing
- Saga Pattern — Order/payment/inventory workflow
- Builder Pattern — Complex object construction
- Specification Pattern — Product filtering
- Outbox Pattern — Reliable Kafka publishing
- Idempotency Pattern — Duplicate request prevention

## Quick Start

### Prerequisites

- Java 21+
- Docker & Docker Compose
- Maven

### Run with Docker Compose

```bash
cp .env.example .env
# Edit .env with your Auth0 credentials
docker compose up --build
```

Access:
- API: http://localhost:8080
- Kafka UI: http://localhost:8081
- Health: http://localhost:8080/actuator/health

### Run locally

```bash
# Start dependencies
docker compose up postgres kafka redis -d

# Run application
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Run tests

```bash
./mvnw test
```

## Auth0 Setup

1. Create an Auth0 account and tenant
2. Create an API with identifier (audience)
3. Configure permissions:
   - `read:products`, `create:products`, `update:products`, `delete:products`
   - `read:orders`, `create:orders`, `cancel:orders`
   - `read:users`, `manage:users`
   - `create:reviews`, `read:reviews`
4. Create roles (CUSTOMER, ADMIN, SELLER, SUPPORT) and assign permissions
5. Set environment variables:
   ```env
   AUTH0_DOMAIN=your-tenant.auth0.com
   AUTH0_AUDIENCE=https://api.ecommerce.com
   AUTH0_ISSUER_URI=https://your-tenant.auth0.com/
   ```

## API Endpoints

### Auth / Profile
```http
GET  /api/v1/me
PUT  /api/v1/me
```

### Products
```http
GET    /api/v1/products?name=&category=&minPrice=&maxPrice=
GET    /api/v1/products/{id}
POST   /api/v1/products
PUT    /api/v1/products/{id}
DELETE /api/v1/products/{id}
```

### Cart
```http
GET    /api/v1/cart
POST   /api/v1/cart/items
PUT    /api/v1/cart/items/{productId}
DELETE /api/v1/cart/items/{productId}
DELETE /api/v1/cart
```

### Checkout
```http
POST /api/v1/checkout
```

### Orders
```http
GET  /api/v1/orders
GET  /api/v1/orders/{id}
GET  /api/v1/orders/{id}/tracking
POST /api/v1/orders/{id}/cancel
```

### Payments
```http
POST /api/v1/payments
GET  /api/v1/payments/{id}
POST /api/v1/payments/webhook
```

### Reviews
```http
GET    /api/v1/products/{productId}/reviews
POST   /api/v1/products/{productId}/reviews
PUT    /api/v1/reviews/{id}
DELETE /api/v1/reviews/{id}
```

## Kafka Topics

| Topic | Partitions | Purpose |
|-------|-----------|---------|
| `order.created` | 3 | Order created events |
| `order.cancelled` | 3 | Order cancelled events |
| `payment.requested` | 3 | Payment processing requests |
| `payment.approved` | 3 | Payment approved events |
| `payment.declined` | 3 | Payment declined events |
| `inventory.reserved` | 3 | Inventory reserved events |
| `inventory.failed` | 3 | Inventory failed events |
| `notification.requested` | 3 | Notification triggers |
| `audit.logged` | 3 | Audit log events |

Dead-letter topics are prefixed with `dlq.`.

## Security

- **Authentication**: Auth0 OAuth2 with JWT validation
- **Authorization**: Role-based access with `@PreAuthorize`
- **OWASP Protections**: Input validation, SQL injection prevention, XSS sanitization, security headers, rate limiting, audit logging
- **CORS**: Configurable allowed origins
- **Rate Limiting**: 100 requests per 60 seconds per IP (configurable)

## Concurrency

- **Optimistic locking** (`@Version`) on Product for stock management
- **Pessimistic locking** via `PessimisticLockingStockService` for critical stock operations
- **Idempotency keys** for checkout and payment webhooks
- **Cart version tracking** for concurrent cart updates
- **Database constraints** (CHECK for non-negative stock)
- **Transaction isolation** with proper boundaries
- **Idempotent Kafka consumers** via processed_events tracking

## Kubernetes Deployment

```bash
# Apply all manifests
kubectl apply -k k8s/

# Or deploy individually
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/configmap.yaml
kubectl apply -f k8s/secret.yaml
kubectl apply -f k8s/postgres.yaml
kubectl apply -f k8s/kafka.yaml
kubectl apply -f k8s/deployment.yaml
kubectl apply -f k8s/service.yaml
kubectl apply -f k8s/ingress.yaml
kubectl apply -f k8s/hpa.yaml

# Port-forward
kubectl port-forward -n ecommerce svc/ecommerce-app 8080:80
```

## Environment Variables

| Variable | Description | Default |
|----------|-------------|---------|
| `SERVER_PORT` | Application port | `8080` |
| `DB_HOST` | PostgreSQL host | `localhost` |
| `DB_PORT` | PostgreSQL port | `5432` |
| `DB_NAME` | Database name | `ecommerce` |
| `DB_USERNAME` | Database user | `ecommerce_user` |
| `DB_PASSWORD` | Database password | `ecommerce_password` |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | Kafka brokers | `localhost:9092` |
| `REDIS_HOST` | Redis host | `localhost` |
| `REDIS_PORT` | Redis port | `6379` |
| `AUTH0_DOMAIN` | Auth0 tenant domain | `your-auth0-domain` |
| `AUTH0_AUDIENCE` | Auth0 API audience | `your-auth0-api-audience` |
| `AUTH0_ISSUER_URI` | Auth0 issuer URI | `https://your-auth0-domain/` |
| `CORS_ALLOWED_ORIGINS` | Allowed CORS origins | `http://localhost:3000` |
| `PAYMENT_PROVIDER_MODE` | Payment mode (`mock`/`live`) | `mock` |
| `LOG_LEVEL` | Logging level | `INFO` |

## Project Structure

```
ecommerce-platform/
├── docs/                          # Documentation
│   ├── architecture/              # System architecture docs
│   ├── security/                  # Security and Auth0 docs
│   ├── kafka/                     # Kafka topics and events
│   ├── database/                  # Database schema and migrations
│   ├── docker/                    # Docker setup guide
│   ├── kubernetes/                # K8s deployment guide
│   ├── testing/                   # Testing strategy
│   └── best-practices/            # Best practices
├── src/
│   ├── main/java/com/example/ecommerce/
│   │   ├── application/           # Use cases, DTOs, ports
│   │   ├── domain/                # Entities, repos, exceptions
│   │   ├── infrastructure/        # Persistence, security, kafka
│   │   ├── presentation/          # REST controllers
│   │   └── shared/                # Shared utilities
│   ├── main/resources/
│   │   ├── db/migration/          # Flyway migrations
│   │   ├── application.yml
│   │   └── application-dev.yml
│   └── test/                      # Tests
├── docker/                        # Docker config files
├── k8s/                           # Kubernetes manifests
├── scripts/                       # Utility scripts
├── docker-compose.yml
├── Dockerfile
├── pom.xml
└── README.md
```

## Troubleshooting

**Application won't start:**
- Ensure PostgreSQL is running and accessible
- Verify Auth0 environment variables are set
- Check Kafka broker is available

**Kafka events not being processed:**
- Verify Kafka broker is healthy
- Check outbox_event table for unpublished events
- Ensure consumer groups are properly configured

**Authentication failures:**
- Verify Auth0 domain and audience are correct
- Ensure JWT token has required permissions
- Check token is not expired

**Concurrency issues:**
- Check database constraint violations in logs
- Verify optimistic locking exceptions are handled
- Ensure idempotency keys are being used

## Testing Strategy

- **Unit Tests**: Domain logic, service layer with mocked dependencies
- **Integration Tests**: Testcontainers for PostgreSQL and Kafka
- **Security Tests**: Authentication and authorization verification
- **Concurrency Tests**: Race condition and overselling prevention
- **Failure Tests**: Error handling and edge cases

```bash
# Run all tests
./mvnw clean test

# Run specific test class
./mvnw test -Dtest=ProductServiceTest
```
