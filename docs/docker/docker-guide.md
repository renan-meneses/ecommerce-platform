# Docker Guide

## Dockerfile — Multi-Stage Build

```dockerfile
# Stage 1: Build
FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests -q

# Stage 2: Runtime
FROM eclipse-temurin:21-jre-alpine AS runtime

RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

COPY --from=builder /app/target/*.jar app.jar

RUN mkdir -p /app/logs && chown -R appuser:appgroup /app

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1

ENV SERVER_PORT=8080 \
    DB_HOST=postgres \
    DB_PORT=5432 \
    DB_NAME=ecommerce \
    DB_USERNAME=ecommerce_user \
    DB_PASSWORD=ecommerce_password \
    SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:9092 \
    REDIS_HOST=redis \
    REDIS_PORT=6379 \
    AUTH0_DOMAIN=your-auth0-domain \
    AUTH0_AUDIENCE=your-auth0-api-audience \
    AUTH0_ISSUER_URI=https://your-auth0-domain/ \
    CORS_ALLOWED_ORIGINS=http://localhost:3000 \
    PAYMENT_PROVIDER_MODE=mock \
    LOG_LEVEL=INFO

ENTRYPOINT ["java", \
    "-jar", \
    "-XX:+UseZGC", \
    "-XX:MaxRAMPercentage=75.0", \
    "-Djava.security.egd=file:/dev/./urandom", \
    "app.jar"]
```

### Stage Breakdown

#### Stage 1: `builder` (Build)
- **Base image**: `maven:3.9-eclipse-temurin-21-alpine` — includes Maven and JDK 21
- **Purpose**: Compile source code and package as a fat JAR
- **Optimization**: `pom.xml` is copied first (caching layer); source is copied after. If only source changes and pom.xml doesn't, Maven's incremental compilation kicks in
- **Flag**: `-DskipTests` skips tests during Docker build (tests run in CI pipeline separately)
- **Flag**: `-q` quiet mode reduces build log noise

#### Stage 2: `runtime` (Production)
- **Base image**: `eclipse-temurin:21-jre-alpine` — minimal JRE only (no compiler), Alpine for small footprint (~50MB JRE)
- **Security**: Non-root user `appuser` created (no shell, no password). `appgroup` for group permissions
- **Health**: Docker `HEALTHCHECK` polls `/actuator/health` every 30s, starts after 30s grace period
- **JVM flags**:
  - `-XX:+UseZGC` — low-latency garbage collector (sub-millisecond pause times)
  - `-XX:MaxRAMPercentage=75.0` — JVM heap uses at most 75% of container memory limit (leaves room for OS, native memory)
  - `-Djava.security.egd=file:/dev/./urandom` — faster secure random seeding (non-blocking)
- **Logs**: Writes to `/app/logs/ecommerce-platform.log` inside the container (persist via volume mount)

## Docker Compose Services Breakdown

```yaml
name: ecommerce-platform

services:
  postgres:     # Database
  redis:        # Cache
  zookeeper:    # Kafka coordinator
  kafka:        # Message broker
  kafka-ui:     # Kafka management UI
  app:          # Spring Boot application
```

### 1. `postgres`

| Property | Value |
|----------|-------|
| **Image** | `postgres:16-alpine` |
| **Port** | `5432:5432` |
| **Database** | `ecommerce` |
| **User** | `ecommerce_user` |
| **Password** | `ecommerce_password` |
| **Volume** | `postgres-data:/var/lib/postgresql/data` (persistent) |
| **Health check** | `pg_isready -U ecommerce_user -d ecommerce` every 10s |
| **Network** | `ecommerce-network` (bridge) |

**Purpose**: Primary database for all transactional data (orders, products, users, payments).

### 2. `redis`

| Property | Value |
|----------|-------|
| **Image** | `redis:7-alpine` |
| **Port** | `6379:6379` |
| **Health check** | `redis-cli ping` every 10s |
| **Network** | `ecommerce-network` |

**Purpose**: Cart caching (`CartCacheService`), rate limiting state, session cache.

### 3. `zookeeper`

| Property | Value |
|----------|-------|
| **Image** | `confluentinc/cp-zookeeper:7.7.1` |
| **Port** | `2181:2181` |
| **Config** | `ZOOKEEPER_CLIENT_PORT=2181`, `ZOOKEEPER_TICK_TIME=2000` |
| **Network** | `ecommerce-network` |

**Purpose**: Kafka cluster coordination, leader election, metadata storage.

### 4. `kafka`

| Property | Value |
|----------|-------|
| **Image** | `confluentinc/cp-kafka:7.7.1` |
| **Ports** | `9092:9092` (external), `29092` (internal) |
| **Depends on** | `zookeeper` (healthy) |
| **Health check** | `kafka-broker-api-versions` every 30s, 10 retries |
| **Network** | `ecommerce-network` |

**Key Config**:
- `KAFKA_ADVERTISED_LISTENERS`: `PLAINTEXT://kafka:29092` (intra-container), `PLAINTEXT_HOST://localhost:9092` (host)
- `KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1` (single broker dev)
- `KAFKA_LOG_RETENTION_HOURS: 168` (7 days retention)

### 5. `kafka-ui`

| Property | Value |
|----------|-------|
| **Image** | `provectuslabs/kafka-ui:v0.7.2` |
| **Port** | `8081:8080` |
| **Depends on** | `kafka` |
| **Network** | `ecommerce-network` |

**Purpose**: Web UI for browsing Kafka topics, messages, consumer groups, and offsets. Access at `http://localhost:8081`.

### 6. `app`

| Property | Value |
|----------|-------|
| **Build** | `context: ., dockerfile: Dockerfile` |
| **Port** | `8080:8080` |
| **Depends on** | `postgres` (healthy), `kafka` (healthy), `redis` (healthy) |
| **Health check** | `/actuator/health` every 30s |
| **Network** | `ecommerce-network` |

**Environment Variables**: See full list below.

## Local Development Setup

### Prerequisites
- Docker Desktop 4.x+ or Docker Engine 24.x+
- Docker Compose v2+
- Java 21 (optional — only needed for IDE-based development without Docker)
- Ports available: 5432, 6379, 2181, 9092, 8080, 8081

### Step 1: Clone and Configure
```bash
git clone <repository-url>
cd ecommerce-platform
cp .env.example .env
# Edit .env with your Auth0 credentials (or leave defaults for mock mode)
```

### Step 2: Start Infrastructure
```bash
docker compose up -d postgres redis zookeeper kafka kafka-ui
```

Wait for all health checks to pass:
```bash
docker compose ps
```

### Step 3: Run the Application

#### Option A: Docker Compose (full stack)
```bash
docker compose up -d app
```

#### Option B: Local JVM (for hot-reload in IDE)
Create `application-dev.yml` pointing to localhost services:
```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Step 4: Verify

```bash
# Health check
curl http://localhost:8080/actuator/health

# OpenAPI docs
open http://localhost:8080/swagger-ui/index.html

# Kafka UI
open http://localhost:8081
```

### Step 5: Stop
```bash
docker compose down
# To remove volumes (reset database):
docker compose down -v
```

## Environment Variables Documentation

| Variable | Default | Description | Required |
|----------|---------|-------------|----------|
| `SERVER_PORT` | `8080` | HTTP server port | No |
| `DB_HOST` | `postgres` (local: `localhost`) | PostgreSQL host | No |
| `DB_PORT` | `5432` | PostgreSQL port | No |
| `DB_NAME` | `ecommerce` | Database name | No |
| `DB_USERNAME` | `ecommerce_user` | Database username | Yes |
| `DB_PASSWORD` | `ecommerce_password` | Database password | Yes |
| `SPRING_KAFKA_BOOTSTRAP_SERVERS` | `kafka:9092` (local: `localhost:9092`) | Kafka broker address | No |
| `REDIS_HOST` | `redis` (local: `localhost`) | Redis host | No |
| `REDIS_PORT` | `6379` | Redis port | No |
| `AUTH0_DOMAIN` | `your-auth0-domain` | Auth0 tenant domain | Yes (for production) |
| `AUTH0_AUDIENCE` | `your-auth0-api-audience` | Auth0 API audience | Yes (for production) |
| `AUTH0_ISSUER_URI` | `https://your-auth0-domain/` | Auth0 issuer URI | Yes (for production) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:3000` | Comma-separated allowed origins | Yes |
| `PAYMENT_PROVIDER_MODE` | `mock` | Payment provider: `mock`, `stripe`, `paypal` | No |
| `LOG_LEVEL` | `INFO` | Application log level | No |

### Environment Variable Sources

- **Local development**: `.env` file (loaded by Docker Compose)
- **Docker Compose**: Defined in `docker-compose.yml` under `app.environment`
- **Kubernetes**: `ConfigMap` (non-sensitive) + `Secret` (sensitive)
- **Production**: Kubernetes Secrets or cloud provider secrets manager

## Volume Management

### Volumes

| Volume Name | Mount Path | Purpose |
|------------|-----------|---------|
| `postgres-data` | `/var/lib/postgresql/data` | Persistent PostgreSQL data |

### Volume Strategy

- **`postgres-data`**: Persists database across container restarts. Named volume (managed by Docker Compose).
- **Application logs**: Written to `/app/logs/` inside the container. In production, use a sidecar logging agent (Fluentd, Filebeat) or stdout (Docker logging driver).
- **No bind mounts for code**: The application is compiled at build time; no live code reload in production.

### Common Volume Commands

```bash
# List volumes
docker volume ls

# Inspect volume location
docker volume inspect ecommerce-platform_postgres-data

# Remove volume (destroys data)
docker compose down -v

# Backup volume
docker run --rm -v ecommerce-platform_postgres-data:/data -v $(pwd):/backup alpine tar czf /backup/postgres-backup.tar.gz -C /data .
```

## Health Checks

### Docker HEALTHCHECK (Dockerfile)
```dockerfile
HEALTHCHECK --interval=30s --timeout=3s --start-period=30s --retries=3 \
    CMD wget -qO- http://localhost:8080/actuator/health || exit 1
```

- **Interval**: Every 30 seconds
- **Timeout**: 3 seconds (must respond within 3s)
- **Start period**: 30 seconds (wait before starting checks — JVM startup)
- **Retries**: 3 failures before marking unhealthy

### Docker Compose Health Check Dependencies
```yaml
depends_on:
  postgres:
    condition: service_healthy
  kafka:
    condition: service_healthy
  redis:
    condition: service_healthy
```

This ensures the application only starts after all dependent services are fully ready.

### Spring Boot Actuator Probes
Spring Boot Actuator exposes three health endpoints used by Kubernetes:
- `/actuator/health` — overall health
- `/actuator/health/liveness` — is the app alive? (container lifecycle)
- `/actuator/health/readiness` — is the app ready to accept traffic?

Configured via `management.endpoint.health.probes.enabled: true`.
