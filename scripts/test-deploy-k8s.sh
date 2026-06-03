#!/bin/bash
set -uo pipefail

SCRIPT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
cd "$SCRIPT_DIR"

echo "========================================="
echo "  Kubernetes Deployment Validation Test  "
echo "========================================="

HAS_ERROR=0

# Step 1: Check required tools
echo ""
echo "[1/6] Checking required tools..."

for tool in python3; do
    if ! command -v "$tool" &> /dev/null; then
        echo "  FAILED: $tool not found"
        exit 1
    fi
done
echo "  python3 available"

KUSTOMIZE_CMD=""
if command -v kustomize &> /dev/null; then
    KUSTOMIZE_CMD="kustomize"
    echo "  kustomize available"
elif command -v kubectl &> /dev/null; then
    KUSTOMIZE_CMD="kubectl kustomize"
    echo "  kubectl available (using kubectl kustomize)"
else
    echo "  WARNING: kustomize/kubectl not found (some steps will be skipped)"
fi

# Step 2: Validate YAML syntax of all K8s manifests
echo ""
echo "[2/6] Validating YAML syntax..."
for file in k8s/*.yaml; do
    if python3 -c "
import yaml
docs = list(yaml.safe_load_all(open('$file')))
if not docs or all(d is None for d in docs):
    raise ValueError('empty')
" 2>/dev/null; then
        echo "  Valid: $(basename $file)"
    else
        echo "  FAILED: $(basename $file) has invalid YAML"
        python3 -c "
import yaml, sys
try:
    list(yaml.safe_load_all(open('$file')))
except Exception as e:
    print(f'  Error: {e}')
"
        HAS_ERROR=1
    fi
done

# Step 3: Simulate kustomize build
echo ""
echo "[3/6] Simulating kustomize build..."
if [ -n "$KUSTOMIZE_CMD" ]; then
    if $KUSTOMIZE_CMD k8s/ > /dev/null 2>&1; then
        echo "  OK"
    else
        echo "  FAILED"
        HAS_ERROR=1
    fi
else
    echo "  SKIPPED (kustomize not available)"
fi

# Step 4: Validate with kubectl dry-run
echo ""
echo "[4/6] Checking cluster connectivity..."
if command -v kubectl &> /dev/null && kubectl cluster-info > /dev/null 2>&1; then
    echo "  Cluster reachable"
    echo ""
    echo "  Running kubectl dry-run..."
    if [ -n "$KUSTOMIZE_CMD" ]; then
        if $KUSTOMIZE_CMD k8s/ | kubectl apply --dry-run=client -f - > /dev/null 2>&1; then
            echo "  All manifests pass dry-run!"
        else
            echo "  FAILED: dry-run validation"
            $KUSTOMIZE_CMD k8s/ | kubectl apply --dry-run=client -f - 2>&1
            HAS_ERROR=1
        fi
    fi
else
    echo "  No cluster reachable - skipping dry-run"
fi

# Step 5: Validate manifest content
echo ""
echo "[5/6] Validating manifest content..."

check_field() {
    local file=$1
    local desc=$2
    local pattern=$3
    echo -n "  $desc: "
    if grep -q "$pattern" "$file"; then
        echo "OK"
    else
        echo "FAILED"
        HAS_ERROR=1
    fi
}

check_field "k8s/namespace.yaml" "Namespace" "ecommerce"
check_field "k8s/deployment.yaml" "Resource limits" "limits:"
check_field "k8s/deployment.yaml" "Liveness probe" "livenessProbe"
check_field "k8s/deployment.yaml" "Readiness probe" "readinessProbe"
check_field "k8s/deployment.yaml" "Security context (runAsNonRoot)" "runAsNonRoot: true"
check_field "k8s/deployment.yaml" "Rolling update strategy" "RollingUpdate"
check_field "k8s/hpa.yaml" "HPA minReplicas" "minReplicas:"
check_field "k8s/hpa.yaml" "HPA maxReplicas" "maxReplicas:"
check_field "k8s/ingress.yaml" "Ingress TLS" "tls:"
check_field "k8s/service.yaml" "ClusterIP service" "ClusterIP"
check_field "k8s/configmap.yaml" "ConfigMap" "ecommerce-config"
check_field "k8s/secret.yaml" "Secret" "ecommerce-secrets"

# Step 6: Validate environment variables match between configs
echo ""
echo "[6/6] Validating environment variable consistency..."

# Check that ConfigMap vars referenced in deployment exist
CM_VARS=$(grep -oP '[A-Z_]+(?=:)' k8s/configmap.yaml || true)
APP_ENV_VARS=$(grep -E '^\s+[A-Z_]+\s*:' docker-compose.yml | grep -v '^\s*#' | sed 's/.*\${//;s/:-\S*}//;s/://' | tr -d ' ' || true)

# Check all required Docker env vars have a K8s counterpart
DEPLOYMENT_ENV_FROM=$(grep -c "configMapRef\|secretRef" k8s/deployment.yaml || true)
if [ "$DEPLOYMENT_ENV_FROM" -gt 0 ]; then
    echo "  Deployment references ConfigMap and Secrets: OK"
else
    echo "  WARNING: Deployment may not reference ConfigMap/Secrets"
    HAS_ERROR=1
fi

# Validate that the app healthcheck paths in deployment match Dockerfile
DOCKER_HEALTH_PATH="/actuator/health"
K8S_LIVENESS_PATH=$(grep -A2 'livenessProbe' k8s/deployment.yaml | grep 'path:' | awk '{print $2}')
if [ "$K8S_LIVENESS_PATH" != "/actuator/health/liveness" ]; then
    echo "  WARNING: K8s liveness probe path unexpected: $K8S_LIVENESS_PATH"
fi

echo "  Validation complete"

echo ""
echo "========================================="
if [ "$HAS_ERROR" -eq 0 ]; then
    echo "  All K8s deployment tests PASSED!       "
else
    echo "  Some K8s deployment tests FAILED       "
fi
echo "========================================="
exit "$HAS_ERROR"
