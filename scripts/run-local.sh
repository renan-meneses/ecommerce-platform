#!/bin/bash
set -euo pipefail

echo "Starting E-Commerce Platform locally with Docker Compose..."

docker compose up --build -d

echo ""
echo "Waiting for services to be ready..."
echo ""

echo "PostgreSQL: localhost:5432"
echo "Redis: localhost:6379"
echo "Kafka: localhost:9092"
echo "Kafka UI: http://localhost:8081"
echo "Application: http://localhost:8080"
echo "Health Check: http://localhost:8080/actuator/health"
echo ""
echo "To stop: docker compose down"
echo "To view logs: docker compose logs -f app"
