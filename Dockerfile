FROM maven:3.9-eclipse-temurin-21-alpine AS builder

WORKDIR /app

COPY pom.xml .
COPY src ./src

RUN mvn clean package -DskipTests -q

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
    SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092 \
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
