# Auth0 Integration Guide

## Overview

The ecommerce platform uses Auth0 as its identity provider, implementing the OAuth 2.0 / OIDC protocol with JWT-based authentication and authorization. The integration uses Spring Security's OAuth 2.0 Resource Server support with custom JWT validation and role/permission extraction.

## Step-by-Step Auth0 Setup

### 1. Create an Auth0 Application

1. Log in to your Auth0 dashboard (`https://manage.auth0.com`)
2. Navigate to **Applications > Applications** and click **Create Application**
3. Name: `Ecommerce Platform API`
4. Choose **Regular Web Application** or **Machine to Machine** (for server-to-server)
5. Select `RS256` as the signing algorithm

### 2. Configure the API

1. Navigate to **Applications > APIs** and click **Create API**
2. Name: `Ecommerce Platform API`
3. Identifier (Audience): `https://api.ecommerce.example.com` (must match `auth0.audience`)
4. Signing Algorithm: `RS256`

### 3. Create Roles and Permissions

#### Roles (defined in Auth0 dashboard under User Management > Roles):

| Role | Description | Spring Security Mapping |
|------|-------------|------------------------|
| `ROLE_CUSTOMER` | Regular buyer | `hasRole('CUSTOMER')` |
| `ROLE_ADMIN` | System administrator | `hasRole('ADMIN')` |
| `ROLE_SELLER` | Product seller/merchant | `hasRole('SELLER')` |
| `ROLE_SUPPORT` | Customer support agent | `hasRole('SUPPORT')` |

#### Permissions (defined in Auth0 API > Permissions):

| Permission | Description | Required Role |
|-----------|-------------|---------------|
| `read:products` | View products | All authenticated |
| `create:products` | Create products | `ROLE_SELLER`, `ROLE_ADMIN` |
| `update:products` | Update products | `ROLE_SELLER`, `ROLE_ADMIN` |
| `delete:products` | Delete products | `ROLE_ADMIN` |
| `read:orders` | View own orders | `ROLE_CUSTOMER` |
| `read:all-orders` | View all orders | `ROLE_SUPPORT`, `ROLE_ADMIN` |
| `create:checkout` | Perform checkout | `ROLE_CUSTOMER` |
| `cancel:orders` | Cancel orders | `ROLE_CUSTOMER` |
| `process:payments` | Process payments | `ROLE_ADMIN` |
| `write:reviews` | Write product reviews | `ROLE_CUSTOMER` |
| `manage:users` | Manage user profiles | `ROLE_ADMIN` |

### 4. Configure Auth0 Rules (for custom claims)

Create an Auth0 Rule to add roles to the JWT token:

```javascript
function addRolesAndPermissions(user, context, callback) {
  context.accessToken['https://ecommerce.com/roles'] = user.roles || [];
  callback(null, user, context);
}
```

This adds the `https://ecommerce.com/roles` claim to the JWT, which is read by `Auth0JwtAuthenticationConverter` at `infrastructure/security/config/Auth0JwtAuthenticationConverter.java:15`.

### 5. Configure Application Properties

```yaml
auth0:
  domain: ${AUTH0_DOMAIN:your-auth0-domain}
  audience: ${AUTH0_AUDIENCE:https://api.ecommerce.example.com}
  issuer-uri: ${AUTH0_ISSUER_URI:https://your-auth0-domain/}
```

Set these via environment variables or Kubernetes Secrets (never hardcode):

| Variable | Description | Source |
|----------|-------------|--------|
| `AUTH0_DOMAIN` | Your Auth0 tenant domain | Auth0 Dashboard |
| `AUTH0_AUDIENCE` | API identifier | Auth0 API settings |
| `AUTH0_ISSUER_URI` | Issuer URI (usually `https://{domain}/`) | Auth0 Domain |

## JWT Validation

### Validation Chain (`SecurityConfig`)

Spring Security's OAuth 2.0 Resource Server is configured with JWT authentication:

1. **Issuer Validation**: Spring Security automatically validates the JWT's `iss` claim against the configured `spring.security.oauth2.resourceserver.jwt.issuer-uri`
2. **Audience Validation**: Custom `AudienceValidator` (`infrastructure/security/config/AudienceValidator.java`) checks that the JWT's `aud` claim contains the configured audience
3. **Signature Verification**: Auth0's JWKS endpoint (`https://{domain}/.well-known/jwks.json`) is used to verify the JWT's RSA signature (RS256)
4. **Expiration**: Standard `exp` claim validation (handled by Nimbus JOSE + JWT library)
5. **Permission Extraction**: `Auth0JwtAuthenticationConverter` extracts:
   - `permissions` claim → `SimpleGrantedAuthority` (e.g., `read:products`)
   - `https://ecommerce.com/roles` claim → `SimpleGrantedAuthority` with `ROLE_` prefix (e.g., `ROLE_CUSTOMER`)

### Token Validation Flow

```
Client Request (Bearer token)
        │
        ▼
SecurityFilterChain
        │
        ▼
BearerTokenAuthenticationFilter
        │
        ▼
NimbusJwtDecoder (fetches JWKS keys)
        │
        ▼
AudienceValidator (checks aud claim)
        │
        ▼
Auth0JwtAuthenticationConverter (extracts authorities)
        │
        ▼
JwtAuthenticationToken (populated SecurityContext)
        │
        ▼
@PreAuthorize / Security matchers enforce access
```

## RBAC Permissions Mapping

### Method-Level Security

The application uses `@EnableMethodSecurity` with `@PreAuthorize` annotations:

```java
@RestController
@RequestMapping("/api/v1/products")
public class ProductController {

    @GetMapping
    @PreAuthorize("permitAll()")
    public List<ProductResponse> getAllProducts() { ... }

    @PostMapping
    @PreAuthorize("hasAuthority('create:products')")
    public ResponseEntity<ProductResponse> createProduct(@Valid @RequestBody ProductRequest request) { ... }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('update:products')")
    public ProductResponse updateProduct(@PathVariable Long id, @Valid @RequestBody ProductRequest request) { ... }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) { ... }
}
```

### Endpoint Access Matrix

| Endpoint | HTTP Method | Authentication | Permissions/Roles |
|----------|-------------|---------------|-------------------|
| `/api/public/**` | ALL | Anonymous | None |
| `/api/v1/products` | GET | Anonymous (public) | None |
| `/api/v1/products/{id}` | GET | Anonymous (public) | None |
| `/api/v1/products` | POST | Authenticated | `create:products` |
| `/api/v1/products/{id}` | PUT | Authenticated | `update:products` |
| `/api/v1/products/{id}` | DELETE | Authenticated | `ROLE_ADMIN` |
| `/api/v1/cart/**` | ALL | Authenticated | `ROLE_CUSTOMER` |
| `/api/v1/checkout` | POST | Authenticated | `create:checkout` |
| `/api/v1/orders/**` | GET | Authenticated | `read:orders` |
| `/api/v1/orders/**` | DELETE | Authenticated | `cancel:orders` |
| `/api/v1/payments/**` | ALL | Authenticated | `process:payments` |
| `/api/v1/reviews/**` | ALL | Authenticated | `write:reviews` |
| `/api/v1/users/**` | ALL | Authenticated | `manage:users` (admin) |
| `/actuator/health/**` | GET | Anonymous | None |
| `/actuator/info` | GET | Anonymous | None |
| `/swagger-ui/**` | GET | Anonymous | None |
| `/v3/api-docs/**` | GET | Anonymous | None |

## OWASP Top 10 Risk Mitigation Strategies

### A01:2025 — Broken Access Control
- OAuth 2.0 / JWT with resource server enforces authentication on all endpoints except public ones
- `@PreAuthorize` annotations enforce authorization at the method level
- `CurrentUserProvider` checks resource ownership before returning data (users can only access their own orders)
- `Auth0JwtAuthenticationConverter` extracts both roles and permissions from JWT claims

### A02:2025 — Cryptographic Failures
- JWTs signed with RS256 (asymmetric RSA) via Auth0-managed keys
- JWKS endpoint provides public keys for signature verification
- Passwords are never stored — authentication is delegated to Auth0
- Database secrets are stored in Kubernetes Secrets (base64 encoded, encrypted at rest)
- TLS enforced by Ingress (`nginx.ingress.kubernetes.io/ssl-redirect: "true"`)
- Spring Security headers configured: HSTS, CSP (`default-src 'self'`), XSS protection, frame options deny

### A03:2025 — Injection
- JPA/Hibernate used with parameterized queries (no raw SQL string concatenation)
- Flyway migrations are versioned and immutable
- Input validation via Jakarta Bean Validation (`@Valid`, `@NotBlank`, `@Positive`, etc.)
- HTML sanitization in `Review.sanitizeComment()` strips HTML tags with regex
- Jackson deserialization configured with `fail-on-unknown-properties: false` and trusted packages restricted

### A04:2025 — Insecure Design
- Hexagonal architecture enforces separation of concerns
- Domain entities encapsulate business rules with state validation
- Rate limiting protects against abuse (Bucket4j, 100 requests/minute/IP)
- Idempotency prevents duplicate order processing
- Event-driven architecture with transactional outbox prevents data loss

### A05:2025 — Security Misconfiguration
- Security headers configured: CSP, XSS protection, frame options, HSTS
- CORS restricts origins to configured whitelist
- Session management is stateless (`SessionCreationPolicy.STATELESS`)
- Default dev profile disables rate limiting for local development
- Actuator endpoints restricted to health, info, metrics, and prometheus only

### A06:2025 — Vulnerable and Outdated Components
- Spring Boot 3.4.4 (latest stable as of project creation)
- Dependencies managed via Maven with version properties
- Regular dependency updates through Dependabot/Renovate integration
- Testcontainers used for integration testing with real dependency versions

### A07:2025 — Identification and Authentication Failures
- Auth0 handles identity management with MFA, brute force protection, and breach detection
- JWT tokens with short expiration times
- Refresh token rotation (configured in Auth0 application settings)
- No local password storage or authentication logic

### A08:2025 — Software and Data Integrity Failures
- Kafka producer idempotence enabled (`enable.idempotence: true`)
- Transactional outbox pattern ensures no event loss
- Consumer-side deduplication via `processed_events` table
- Flyway checksum validation prevents tampered migrations
- Docker images built with specific version tags (no `latest` in production)

### A09:2025 — Security Logging and Monitoring Failures
- Audit logging for all critical operations (checkout, cancel, payment)
- Structured logging with correlation IDs distributed across services
- Prometheus metrics exposed via Actuator (`/actuator/prometheus`)
- Kafka dead-letter topic for failed event processing

### A10:2025 — Server-Side Request Forgery (SSRF)
- Payment provider integration uses whitelisted URLs only
- No user-supplied URLs are fetched server-side
- Ingress rate limiting mitigates SSRF amplification attacks

## API Security Checklist

- [x] Authentication: OAuth 2.0 / JWT via Auth0
- [x] Authorization: Role-based and permission-based via `@PreAuthorize`
- [x] Input validation: Jakarta Bean Validation annotations
- [x] Output sanitization: HTML tag stripping in reviews
- [x] CORS: Whitelist-based with `cors.allowed-origins`
- [x] CSRF: Disabled (stateless API with Bearer tokens)
- [x] Rate limiting: Bucket4j per-IP token bucket
- [x] HTTPS: TLS termination at Ingress level
- [x] Security headers: CSP, XSS, frame options, HSTS
- [x] Idempotency: Idempotency keys for checkout
- [x] Audit logging: All state-changing operations logged
- [x] Secrets management: Kubernetes Secrets with environment variables
- [x] Dependency scanning: Maven with regular updates
- [x] API documentation: OpenAPI/Swagger via SpringDoc
- [x] Health checks: Spring Boot Actuator with liveness/readiness probes
- [x] Error handling: Consistent error response format with no stack traces

## Secure Password and Token Handling

- **No passwords stored**: Authentication is fully delegated to Auth0
- **JWT tokens**: Stored client-side only (browser localStorage or mobile secure storage)
- **Token validation**: Server validates signature, issuer, audience, and expiration on every request
- **Kafka credentials**: Currently using PLAINTEXT (development only); TLS + SASL/SCRAM recommended for production
- **Database credentials**: Stored in Kubernetes Secrets, never in code or config files
- **Secrets rotation**: Auth0 client secrets can be rotated through Auth0 dashboard without downtime
- **Environment**: `.env.example` documents required variables without real values

## CORS Policy

```java
CorsConfiguration configuration = new CorsConfiguration();
configuration.setAllowedOrigins(Arrays.asList(allowedOrigins));
configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
configuration.setAllowedHeaders(List.of("*"));
configuration.setExposedHeaders(List.of("X-Correlation-Id", "X-RateLimit-Remaining"));
configuration.setAllowCredentials(true);
configuration.setMaxAge(3600L);
```

Configured via `cors.allowed-origins` environment variable (comma-separated, e.g., `http://localhost:3000,https://app.example.com`).

## Input Validation Rules

Jakarta Bean Validation annotations on all request DTOs:

| DTO | Validation |
|-----|-----------|
| `ProductRequest` | `@NotBlank name`, `@NotNull @Positive price`, `@NotNull @Min(0) stockQuantity`, `@NotBlank category` |
| `CheckoutRequest` | `@NotNull paymentMethod`, `idempotencyKey` (optional) |
| `AddCartItemRequest` | `@NotNull productId`, `@Positive quantity` |
| `UpdateCartItemRequest` | `@Positive quantity` |
| `ReviewRequest` | `@NotNull @Min(1) @Max(5) rating`, `comment` (optional) |
| `PaymentRequest` | `@NotNull paymentMethod` |
| `UpdateProfileRequest` | `@NotBlank name`, `@Email email` |

## Rate Limiting Strategy

- **Tool**: Bucket4j with per-IP token bucket algorithm
- **Default limit**: 100 requests per 60-second window per IP
- **Behavior**: Returns `429 Too Many Requests` with `X-RateLimit-Retry-After` header when exceeded
- **Headers**: `X-RateLimit-Remaining` included on successful requests
- **IP extraction**: Respects `X-Forwarded-For` header when behind proxy
- **Dev mode**: Rate limiting can be disabled via `ecommerce.rate-limiting.enabled: false` in dev profile
- **Configuration**: `ecommerce.rate-limiting.default-limit` and `ecommerce.rate-limiting.default-window-seconds`
- **Implementation**: `RateLimitingInterceptor` at `infrastructure/ratelimit/RateLimitingInterceptor.java` with `ConcurrentHashMap<String, Bucket>` for storage

## Audit Logging Strategy

- **Storage**: `audit_logs` table in PostgreSQL
- **Implementation**: `DatabaseAuditLogger` at `infrastructure/audit/DatabaseAuditLogger.java`
- **Audited actions**: Checkout, order cancellation, payment processing, payment approval/decline
- **Audit fields**: `action`, `resourceType`, `resourceId`, `userId`, `details`, `correlationId`, `createdAt`
- **Correlation**: Uses `MDC.get("correlationId")` from the `CorrelationIdFilter`
- **Logging**: Audit events are also logged via SLF4J at INFO level for real-time monitoring
- **Retention**: Application logs are rotated at 100MB with 30-day history
- **Querying**: Indexes on `action`, `resource_type + resource_id`, `user_id`, and `created_at`
