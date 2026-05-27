# Kubernetes Deployment Guide

## Architecture

```
┌─────────────────────────────────────────────────────────────────────┐
│                        Kubernetes Cluster                           │
│                                                                     │
│  ┌──────────────────┐   ┌──────────────────────────────────────┐   │
│  │   Namespace:      │   │   Namespace: ecommerce              │   │
│  │   ingress-nginx   │   │                                      │   │
│  │   ┌────────────┐  │   │  ┌────────────────────────────────┐  │   │
│  │   │Ingress     │──┼──┼──│  Ingress Controller             │  │   │
│  │   │Controller  │  │   │  │  (nginx-ingress)               │  │   │
│  │   └────────────┘  │   │  └────────────┬───────────────────┘  │   │
│  └──────────────────┘   │               │                        │   │
│                         │               ▼                        │   │
│                         │  ┌────────────────────────────────┐  │   │
│                         │  │  Service: ecommerce-app        │  │   │
│                         │  │  Type: ClusterIP, Port: 80    │  │   │
│                         │  └────────────┬───────────────────┘  │   │
│                         │               │                        │   │
│                         │               ▼                        │   │
│                         │  ┌────────────────────────────────┐  │   │
│                         │  │  Deployment: ecommerce-app     │  │   │
│                         │  │  Replicas: 3 (HPA: 2-10)      │  │   │
│                         │  │  Strategy: RollingUpdate       │  │   │
│                         │  │  (maxSurge: 1, maxUnavail: 0) │  │   │
│                         │  └────────────────────────────────┘  │   │
│                         │                                      │   │
│                         │  ┌───────────────────────────────┐   │   │
│                         │  │ StatefulSet: ecommerce-postgres│  │   │
│                         │  │ Replicas: 1, Volume: 10Gi     │  │   │
│                         │  │ Service: Headless (ClusterIP:None)│  │   │
│                         │  └───────────────────────────────┘   │   │
│                         │                                      │   │
│                         │  ┌───────────────────────────────┐   │   │
│                         │  │ StatefulSet: ecommerce-kafka  │   │   │
│                         │  │ Deployment: ecommerce-zookeeper│   │   │
│                         │  │ Replicas: 1 each              │   │   │
│                         │  └───────────────────────────────┘   │   │
│                         │                                      │   │
│                         │  ConfigMap: ecommerce-config         │   │
│                         │  Secret: ecommerce-secrets           │   │
│                         │  HPA: ecommerce-app-hpa              │   │
│                         └──────────────────────────────────────┘   │
└─────────────────────────────────────────────────────────────────────┘
```

## Namespace

```yaml
apiVersion: v1
kind: Namespace
metadata:
  name: ecommerce
```

All ecommerce resources are isolated in the `ecommerce` namespace. Resources in different namespaces cannot communicate unless explicitly configured via NetworkPolicies.

## Deployment Strategy (Rolling Updates)

### Configuration

```yaml
spec:
  replicas: 3
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
```

| Parameter | Value | Explanation |
|-----------|-------|-------------|
| `strategy.type` | `RollingUpdate` | Gradual replacement of pods |
| `maxSurge` | `1` | At most 1 extra pod above desired count during update |
| `maxUnavailable` | `0` | Zero downtime — always keep 3 pods serving traffic |

### Update Flow

```
Initial: [pod-A] [pod-B] [pod-C]  (3 replicas, all running v1)
         │
         Trigger: image tag updated to v2
         │
         ▼
Step 1:  Create new pod (v2):     [pod-A] [pod-B] [pod-C] [pod-D(v2)]
         (maxSurge=1 allows 1 extra)
         │
         ▼
Step 2:  New pod becomes Ready:   [pod-A] [pod-B] [pod-C] [pod-D(v2)]
         │
         ▼
Step 3:  Terminate old pod (v1):  [pod-A(v1)] [pod-B(v1)] [pod-C(v1)] [pod-D(v2)]
         Pod-A deleted
         │
         ▼
Step 4:  New pod fills gap:       [pod-B(v1)] [pod-C(v1)] [pod-D(v2)] [pod-E(v2)]
         │
Step 5-8: Continue until all pods are v2
         │
         ▼
Final:   [pod-X(v2)] [pod-Y(v2)] [pod-Z(v2)]  (3 replicas, all v2)
```

**MaxUnavailable: 0** ensures:
- No traffic disruption during deployment
- Sufficient capacity for request handling throughout the update
- Slower rollout (pods are replaced one at a time) — acceptable for low-downtime requirements

## ConfigMaps and Secrets

### ConfigMap (`ecommerce-config`)

Non-sensitive configuration data:

```yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: ecommerce-config
  namespace: ecommerce
data:
  SERVER_PORT: "8080"
  DB_HOST: "ecommerce-postgres"
  DB_PORT: "5432"
  DB_NAME: "ecommerce"
  SPRING_KAFKA_BOOTSTRAP_SERVERS: "ecommerce-kafka:9092"
  REDIS_HOST: "ecommerce-redis"
  REDIS_PORT: "6379"
  CORS_ALLOWED_ORIGINS: "https://app.example.com"
  PAYMENT_PROVIDER_MODE: "mock"
  LOG_LEVEL: "INFO"
  SPRING_PROFILES_ACTIVE: "k8s"
```

**Reference in Deployment**:
```yaml
envFrom:
  - configMapRef:
      name: ecommerce-config
```

### Secret (`ecommerce-secrets`)

Sensitive data (base64 encoded in YAML, encrypted at rest in etcd):

```yaml
apiVersion: v1
kind: Secret
metadata:
  name: ecommerce-secrets
  namespace: ecommerce
type: Opaque
stringData:
  DB_USERNAME: "ecommerce_user"
  DB_PASSWORD: "ecommerce_password"
  AUTH0_DOMAIN: "your-auth0-domain"
  AUTH0_AUDIENCE: "your-auth0-api-audience"
  AUTH0_ISSUER_URI: "https://your-auth0-domain/"
```

**Best Practices**:
- Never commit real secrets to version control (use SealedSecrets, External Secrets Operator, or Vault)
- `stringData` accepts plain text (Kubernetes encodes to base64 on apply)
- Use `stringData` instead of pre-base64-encoded `data` for readability
- Rotate secrets regularly via external operator (e.g., `external-secrets.io`)

**Reference in Deployment**:
```yaml
envFrom:
  - secretRef:
      name: ecommerce-secrets
```

## Services and Ingress

### Service (`ecommerce-app`)

```yaml
apiVersion: v1
kind: Service
metadata:
  name: ecommerce-app
  namespace: ecommerce
spec:
  type: ClusterIP
  selector:
    app: ecommerce-app
  ports:
    - name: http
      port: 80
      targetPort: 8080
      protocol: TCP
```

| Property | Value | Explanation |
|----------|-------|-------------|
| `type` | `ClusterIP` | Internal-only service (not exposed externally) |
| `port` | `80` | Service port (Ingress routes to this) |
| `targetPort` | `8080` | Application container port (matches `server.port`) |
| `selector` | `app: ecommerce-app` | Routes to pods with this label |

### Headless Service (`ecommerce-postgres`, `ecommerce-kafka`)

StatefulSets use headless services (`clusterIP: None`) for stable network identities:
- Each pod gets a DNS name: `{pod-name}.{service-name}.{namespace}.svc.cluster.local`
- PostgreSQL: `ecommerce-postgres-0.ecommerce-postgres.ecommerce.svc.cluster.local`
- Used for leader election and direct pod-to-pod communication

### Ingress (`ecommerce-ingress`)

```yaml
apiVersion: networking.k8s.io/v1
kind: Ingress
metadata:
  name: ecommerce-ingress
  namespace: ecommerce
  annotations:
    nginx.ingress.kubernetes.io/rewrite-target: /
    nginx.ingress.kubernetes.io/ssl-redirect: "true"
    nginx.ingress.kubernetes.io/proxy-body-size: "8m"
    nginx.ingress.kubernetes.io/rate-limit: "100r/m"
spec:
  ingressClassName: nginx
  rules:
    - host: api.ecommerce.example.com
      http:
        paths:
          - path: /
            pathType: Prefix
            backend:
              service:
                name: ecommerce-app
                port:
                  number: 80
  tls:
    - hosts:
        - api.ecommerce.example.com
      secretName: ecommerce-tls
```

**Annotations**:
| Annotation | Value | Purpose |
|-----------|-------|---------|
| `rewrite-target` | `/` | Rewrite incoming paths to root |
| `ssl-redirect` | `true` | Force HTTPS (301 redirect HTTP → HTTPS) |
| `proxy-body-size` | `8m` | Max request body size (product images) |
| `rate-limit` | `100r/m` | Ingress-level rate limiting per client IP |

**TLS**: The `ecommerce-tls` Secret must contain a TLS certificate (e.g., from Let's Encrypt via cert-manager):
```bash
kubectl create secret tls ecommerce-tls \
  --cert=path/to/tls.crt \
  --key=path/to/tls.key \
  -n ecommerce
```

## Health Checks

### Liveness Probe

```yaml
livenessProbe:
  httpGet:
    path: /actuator/health/liveness
    port: 8080
  initialDelaySeconds: 60
  periodSeconds: 15
  timeoutSeconds: 5
  failureThreshold: 3
```

**Purpose**: Determines if the pod should be restarted. If the application is deadlocked or stuck, this probe fails and Kubernetes restarts the pod.

**Behavior**:
- Starts 60s after pod start (allows JVM to boot)
- Checks every 15s
- 3 consecutive failures → restart
- Total time to restart: ~45s (3 × 15s)

### Readiness Probe

```yaml
readinessProbe:
  httpGet:
    path: /actuator/health/readiness
    port: 8080
  initialDelaySeconds: 30
  periodSeconds: 10
  timeoutSeconds: 3
  failureThreshold: 3
```

**Purpose**: Determines if the pod can serve traffic. If the application is not ready (e.g., connecting to database, loading cache), the pod is removed from Service endpoints.

**Behavior**:
- Starts 30s after pod start
- Checks every 10s
- 3 consecutive failures → removed from service

### Startup Probe

```yaml
startupProbe:
  httpGet:
    path: /actuator/health
    port: 8080
  initialDelaySeconds: 10
  periodSeconds: 5
  failureThreshold: 30
```

**Purpose**: Protects slower-starting pods from being killed by the liveness probe. Gives up to 150s (30 × 5s) for the application to fully start.

**Behavior**:
- Runs during initial startup only
- 30 failure threshold = up to 150 seconds startup time
- Once successful, liveness probe takes over

### Probe Endpoints

Spring Boot Actuator's probe endpoints aggregate downstream dependency health:
- `/actuator/health/liveness` — checks if the application internals are healthy (JVM, threads)
- `/actuator/health/readiness` — checks if downstream services are reachable (database, Kafka, Redis)
- `/actuator/health` — full health check (used as startup probe)

## Horizontal Pod Autoscaler

```yaml
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: ecommerce-app-hpa
  namespace: ecommerce
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: ecommerce-app
  minReplicas: 2
  maxReplicas: 10
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
    - type: Resource
      resource:
        name: memory
        target:
          type: Utilization
          averageUtilization: 80
  behavior:
    scaleUp:
      stabilizationWindowSeconds: 60
      policies:
        - type: Percent
          value: 100
          periodSeconds: 60
    scaleDown:
      stabilizationWindowSeconds: 300
      policies:
        - type: Percent
          value: 10
          periodSeconds: 60
```

### Scaling Metrics

| Metric | Target | Behavior |
|--------|--------|----------|
| CPU utilization | 70% avg | Scale up when sustained above 70% |
| Memory utilization | 80% avg | Scale up when sustained above 80% |

### Scaling Behavior

| Direction | Stabilization Window | Policy |
|-----------|---------------------|--------|
| **Scale up** | 60 seconds | Add up to 100% more pods per minute (aggressive) |
| **Scale down** | 300 seconds (5 min) | Reduce at most 10% of pods per minute (conservative) |

**Why asymmetric policies**:
- **Fast scale-up**: Handle traffic spikes quickly (flash sales, promotions)
- **Slow scale-down**: Avoid thrashing; traffic may return or new connections are being established

### Resource Targets

```yaml
resources:
  requests:
    memory: "512Mi"
    cpu: "250m"
  limits:
    memory: "1Gi"
    cpu: "500m"
```

| Resource | Request | Limit | Ratio |
|----------|---------|-------|-------|
| CPU | 250 millicores (0.25 core) | 500 millicores (0.5 core) | 2x burst |
| Memory | 512 MiB | 1 GiB | 2x burst |

**Request**: Guaranteed minimum. Used by HPA and scheduler for pod placement.
**Limit**: Hard cap. Pod is throttled (CPU) or OOM-killed (memory) if exceeded.

## Security Context

### Pod Security Context

```yaml
securityContext:
  runAsNonRoot: true
  runAsUser: 1001
  fsGroup: 1001
```

| Setting | Value | Purpose |
|---------|-------|---------|
| `runAsNonRoot` | `true` | Prevents container from running as root |
| `runAsUser` | `1001` | Matches `appuser` UID from Dockerfile |
| `fsGroup` | `1001` | File system group ownership for mounted volumes |

### Container Security Context

```yaml
securityContext:
  allowPrivilegeEscalation: false
  readOnlyRootFilesystem: false
  capabilities:
    drop:
      - ALL
```

| Setting | Value | Purpose |
|---------|-------|---------|
| `allowPrivilegeEscalation` | `false` | Prevents privilege escalation via suid binaries |
| `readOnlyRootFilesystem` | `false` | Allows log file writes (set `true` and use tempDir for logs in production) |
| `capabilities.drop` | `ALL` | Removes all Linux capabilities (principle of least privilege) |

## Kustomize

Resources are managed via Kustomize (`kustomization.yaml`):

```yaml
apiVersion: kustomize.config.k8s.io/v1beta1
kind: Kustomization

namespace: ecommerce

resources:
  - namespace.yaml
  - configmap.yaml
  - secret.yaml
  - postgres.yaml
  - kafka.yaml
  - deployment.yaml
  - service.yaml
  - ingress.yaml
  - hpa.yaml
```

### Apply to Cluster

```bash
# Apply all resources
kubectl apply -k k8s/

# Check status
kubectl get all -n ecommerce

# Watch pods during rollout
kubectl get pods -n ecommerce -w

# Tail application logs
kubectl logs -n ecommerce -l app=ecommerce-app -f

# Test connectivity
kubectl port-forward -n ecommerce svc/ecommerce-app 8080:80
curl http://localhost:8080/actuator/health
```

### Resource Ordering

1. `namespace.yaml` — creates ecommerce namespace
2. `configmap.yaml` — injects non-sensitive configuration
3. `secret.yaml` — injects sensitive configuration
4. `postgres.yaml` — StatefulSet + headless Service
5. `kafka.yaml` — Kafka StatefulSet + Zookeeper Deployment + Services
6. `deployment.yaml` — application Deployment (depends on DB and Kafka)
7. `service.yaml` — ClusterIP Service for the app
8. `ingress.yaml` — Ingress for external traffic
9. `hpa.yaml` — autoscaling configuration

## Production Considerations

1. **StatefulSet scaling**: Postgres and Kafka are StatefulSets with 1 replica each. For production, increase Postgres replicas with Patroni or Zalando operator, and Kafka partitions + replication factor for HA.
2. **Network policies**: Add `NetworkPolicy` resources to restrict pod-to-pod communication.
3. **Pod disruption budgets**: Add PDB to ensure minimum availability during voluntary disruptions:
   ```yaml
   apiVersion: policy/v1
   kind: PodDisruptionBudget
   metadata:
     name: ecommerce-app-pdb
   spec:
     minAvailable: 2
     selector:
       matchLabels:
         app: ecommerce-app
   ```
4. **Resource quotas**: Set `ResourceQuota` on the namespace to prevent resource exhaustion.
5. **Secrets management**: Use SealedSecrets or External Secrets Operator for GitOps-friendly secret management.
