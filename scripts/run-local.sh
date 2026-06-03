#!/bin/bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$SCRIPT_DIR"

echo "Starting E-Commerce Platform locally with Docker Compose..."

# Clean up any previous run first
docker compose down --remove-orphans 2>/dev/null || true

# Start all services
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
echo "To view logs: docker compose logs -f app"
echo "To stop: docker compose down"
