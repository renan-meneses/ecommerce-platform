#!/bin/bash
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$SCRIPT_DIR"

echo "=========================================="
echo "  Local Deployment Test (Docker Compose)  "
echo "=========================================="

# Step 1: Build the project with Maven
echo ""
echo "[1/6] Building project with Maven..."
if ! mvn clean package -DskipTests -q; then
    echo "FAILED: Maven build failed"
    exit 1
fi
echo "  OK"

# Step 2: Validate Dockerfile syntax
echo ""
echo "[2/6] Validating Dockerfile..."
if ! docker build -t ecommerce-platform:test -f Dockerfile . > /dev/null 2>&1; then
    echo "FAILED: Docker image build failed"
    exit 1
fi
echo "  OK"

# Step 3: Validate Docker Compose configuration
echo ""
echo "[3/6] Validating Docker Compose configuration..."
if ! docker compose config > /dev/null 2>&1; then
    echo "FAILED: Invalid Docker Compose configuration"
    exit 1
fi
echo "  OK"

# Step 4: Clean up any previous run
echo ""
echo "[4/6] Cleaning up previous containers..."
docker compose down --remove-orphans 2>/dev/null || true
echo "  OK"

# Step 5: Start services and wait for health
echo ""
echo "[5/6] Starting infrastructure services..."
docker compose up -d postgres redis zookeeper 2>&1

echo "  Waiting for services to be healthy..."
wait_service() {
    local name=$1
    local max_attempts=${2:-30}
    local interval=${3:-3}
    echo -n "  $name: "
    for i in $(seq 1 "$max_attempts"); do
        if docker compose ps --format "{{.Name}}\t{{.Status}}" 2>/dev/null | \
           grep -q "$name.*healthy"; then
            echo "healthy"
            return 0
        fi
        if [ "$i" -eq "$max_attempts" ]; then
            echo "FAILED (not healthy after $((max_attempts * interval))s)"
            docker compose logs "$name" --tail 20
            return 1
        fi
        sleep "$interval"
    done
}

wait_service "ecommerce-postgres" 20 3 || exit 1
wait_service "ecommerce-redis" 10 3 || exit 1
wait_service "ecommerce-zookeeper" 15 3 || exit 1

echo ""
echo "  Starting Kafka (may take up to 2 minutes)..."
docker compose up -d kafka 2>&1
wait_service "ecommerce-kafka" 40 5 || exit 1

echo ""
echo "  Starting application..."
docker compose up -d app --build 2>&1
wait_service "ecommerce-app" 60 5 || exit 1

# Step 6: Run API smoke tests
echo ""
echo "[6/6] Running smoke tests..."

echo -n "  Health endpoint: "
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health)
if [ "$HTTP_CODE" -eq 200 ]; then
    echo "OK (200)"
else
    echo "FAILED ($HTTP_CODE)"
    docker compose logs app --tail 30
    docker compose down --remove-orphans || true
    exit 1
fi

echo -n "  Liveness endpoint: "
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health/liveness)
if [ "$HTTP_CODE" -eq 200 ]; then
    echo "OK (200)"
else
    echo "FAILED ($HTTP_CODE)"
    docker compose logs app --tail 30
    docker compose down --remove-orphans || true
    exit 1
fi

echo -n "  Readiness endpoint: "
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/actuator/health/readiness)
if [ "$HTTP_CODE" -eq 200 ]; then
    echo "OK (200)"
else
    echo "FAILED ($HTTP_CODE)"
    docker compose logs app --tail 30
    docker compose down --remove-orphans || true
    exit 1
fi

echo -n "  Products endpoint: "
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/api/v1/products)
if [ "$HTTP_CODE" -eq 200 ]; then
    echo "OK (200)"
else
    echo "FAILED ($HTTP_CODE)"
    docker compose down --remove-orphans || true
    exit 1
fi

echo -n "  Swagger UI: "
HTTP_CODE=$(curl -s -o /dev/null -w "%{http_code}" http://localhost:8080/swagger-ui/index.html)
if [ "$HTTP_CODE" -eq 200 ]; then
    echo "OK (200)"
else
    echo "FAILED ($HTTP_CODE)"
    docker compose down --remove-orphans || true
    exit 1
fi

echo ""
echo "=========================================="
echo "  All deployment tests PASSED!            "
echo "=========================================="

# Cleanup
echo ""
echo "Cleaning up..."
docker compose down --remove-orphans || true
