# Testing Strategy

## Test Pyramid

```
                    ┌──────────────────────┐
                    │   E2E Tests (Few)    │
                    │  Full system tests   │
                    └──────────┬───────────┘
                    ┌──────────┴───────────┐
                    │  Integration Tests   │
                    │  (Testcontainers)    │
                    │  Kafka, DB, Security │
                    └──────────┬───────────┘
                    ┌──────────┴───────────┐
                    │   Contract Tests     │
                    │  API compatibility   │
                    └──────────┬───────────┘
                    ┌──────────┴───────────┐
                    │   Unit Tests (Many)  │
                    │ Domain, Services    │
                    └──────────────────────┘
```

## Test Directory Structure

```
src/test/java/com/example/ecommerce/
├── application/
│   └── service/
│       ├── CartServiceTest.java
│       ├── OrderServiceTest.java
│       ├── PaymentServiceTest.java
│       ├── ProductServiceTest.java
│       ├── ReviewServiceTest.java
│       └── UserServiceTest.java
├── domain/
│   └── model/
│       ├── CartTest.java
│       ├── OrderTest.java
│       ├── PaymentTest.java
│       ├── ProductTest.java
│       └── ReviewTest.java
├── infrastructure/
│   ├── kafka/
│   ├── persistence/
│   └── security/
└── presentation/
    ├── advice/
    └── controller/
```

## 1. Unit Test Strategy

### Scope
- Domain entities (Product, Order, Cart, Payment, Review, User)
- Domain value objects (enums, specifications)
- Application services (tested with mocked ports)
- Infrastructure components in isolation

### Testing Framework
- **JUnit 5** (Jupiter): Test runner and assertions
- **Mockito**: Mocking framework for dependencies
- **AssertJ**: Fluent assertions for better readability

### Domain Entity Tests

Test business rules and state machines in isolation — no Spring context needed.

```java
class OrderTest {

    @Test
    void shouldCreateOrderWithCreatedStatus() {
        var order = new Order(1L, List.of(), BigDecimal.valueOf(100));
        assertThat(order.getStatus()).isEqualTo(OrderStatus.CREATED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.PENDING);
    }

    @Test
    void shouldTransitionToPaymentApproved() {
        var order = new Order(1L, List.of(), BigDecimal.valueOf(100));
        order.approvePayment();
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentStatus.APPROVED);
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAYMENT_APPROVED);
    }

    @Test
    void shouldThrowWhenCancellingAfterShipping() {
        var order = new Order(1L, List.of(), BigDecimal.valueOf(100));
        order.approvePayment();
        order.startProcessing();
        order.ship();
        assertThatThrownBy(order::cancel)
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Cannot cancel");
    }

    @Test
    void shouldOnlyBeCancellableFromCertainStatuses() {
        var order = new Order(1L, List.of(), BigDecimal.valueOf(100));
        assertThat(order.isCancellable()).isTrue();  // CREATED
        order.approvePayment();
        assertThat(order.isCancellable()).isTrue();  // PAYMENT_APPROVED
        order.deliver();
        assertThat(order.isCancellable()).isFalse(); // DELIVERED
    }
}
```

### Application Service Tests

Services are tested with mocked `Port` interfaces (not concrete implementations):

```java
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;
    @Mock
    private CartService cartService;
    @Mock
    private CurrentUserPort currentUserPort;
    @Mock
    private EventPublisher eventPublisher;
    @Mock
    private IdempotencyStore idempotencyStore;
    @Mock
    private AuditLogger auditLogger;

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository,
                cartService, currentUserPort, eventPublisher,
                idempotencyStore, auditLogger);
    }

    @Test
    void shouldThrowWhenOrderDoesNotBelongToUser() {
        when(orderRepository.findById(1L)).thenReturn(Optional.of(createOrder(2L)));
        assertThatThrownBy(() -> orderService.getOrderById(1L, 1L))
            .isInstanceOf(UnauthorizedException.class);
    }

    @Test
    void shouldRejectDuplicateCheckout() {
        when(idempotencyStore.exists("dup-key")).thenReturn(true);
        var request = new CheckoutRequest(null, "dup-key");
        assertThatThrownBy(() -> orderService.checkout(1L, request))
            .isInstanceOf(DuplicateCheckoutException.class);
    }
}
```

### What to Test in Unit Tests
- All entity state transitions (happy path and edge cases)
- Validation logic (null checks, range checks, business rules)
- Exception paths (insufficient stock, unauthorized access)
- Repository interaction verification (save was called, findById was called)
- Event publishing verification (eventPublisher.publish was called)

### What NOT to Test in Unit Tests
- Database interaction (covered by integration tests)
- Kafka message broker behavior (covered by integration tests)
- HTTP serialization/deserialization (covered by integration/contract tests)
- Spring context loading (covered by integration tests)

## 2. Integration Test Strategy (Testcontainers)

### Scope
- Spring Data JPA repositories
- Flyway migrations
- JPA entity mappings and relationships
- Full service layer with real database
- Kafka consumer/producer flows
- Redis caching

### Testcontainers Setup

```java
@Testcontainers
@SpringBootTest
class OrderRepositoryIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("ecommerce-test")
            .withUsername("test")
            .withPassword("test");

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.7.1"));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("spring.kafka.bootstrap-servers", kafka::getBootstrapServers);
    }

    @Autowired
    private SpringDataOrderRepository orderRepository;

    @Test
    void shouldPersistAndRetrieveOrder() {
        var entity = new OrderEntity();
        entity.setUserId(1L);
        entity.setTotalAmount(BigDecimal.valueOf(99.99));
        entity.setStatus("CREATED");
        entity.setPaymentStatus("PENDING");

        var saved = orderRepository.save(entity);
        var found = orderRepository.findById(saved.getId());

        assertThat(found).isPresent();
        assertThat(found.get().getTotalAmount()).isEqualByComparingTo(BigDecimal.valueOf(99.99));
    }
}
```

### Testcontainers Configuration (pom.xml)

Key dependencies already included:
```xml
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers</artifactId>
    <version>${testcontainers.version}</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>postgresql</artifactId>
    <version>${testcontainers.version}</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>kafka</artifactId>
    <version>${testcontainers.version}</version>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>junit-jupiter</artifactId>
    <version>${testcontainers.version}</version>
    <scope>test</scope>
</dependency>
```

### What to Test in Integration Tests
- Repository save/find/delete operations
- Cascade persistence (Order → OrderItem, Cart → CartItem)
- Optimistic locking version increments
- Custom queries and derived query methods
- Flyway migration execution
- JPA entity mappings (lazy loading, cascades)
- Full service flow from controller to database (with `@SpringBootTest`)

### Test Slice Configuration

```java
// Focused repository test (loads only JPA layer)
@DataJpaTest
class ProductEntityTest {
    @Autowired
    private TestEntityManager entityManager;

    @Test
    void shouldEnforceStockNonNegative() { ... }
}

// Focused security test (loads only security layer)
@WebMvcTest(controllers = ProductController.class)
class ProductControllerSecurityTest { ... }
```

## 3. Contract Test Strategy

### Approach: Spring Cloud Contract or Manual API Tests

Contract tests verify that the API (REST endpoints) conforms to the documented contract (OpenAPI spec).

### OpenAPI / Swagger Contract

The project uses SpringDoc (`springdoc-openapi-starter-webmvc-ui`) to auto-generate OpenAPI 3.0 specs from controller annotations.

### Contract Verification

```java
@WebMvcTest(ProductController.class)
class ProductControllerContractTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ProductService productService;

    @Test
    void shouldReturnProductsList() throws Exception {
        when(productService.getAllProducts(any()))
            .thenReturn(List.of(new ProductResponse(...)));

        mockMvc.perform(get("/api/v1/products")
                .accept(MediaType.APPLICATION_JSON))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$", hasSize(1)))
            .andExpect(jsonPath("$[0].name").value("Product Name"));
    }

    @Test
    void shouldReturn400ForInvalidProduct() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"price\": -10}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
```

### Contract Documentation
- OpenAPI spec available at `/v3/api-docs` (JSON/YAML)
- Swagger UI at `/swagger-ui/index.html`
- Operations are documented with `@Operation` and `@ApiResponse` annotations

## 4. Kafka Test Strategy

### Embedded Kafka with Testcontainers

Kafka integration tests use `KafkaContainer` from Testcontainers to simulate a real message broker.

```java
@Testcontainers
@SpringBootTest
class OrderEventConsumerTest {

    @Container
    static KafkaContainer kafka = new KafkaContainer(
            DockerImageName.parse("confluentinc/cp-kafka:7.7.1"));

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private SpringDataProcessedEventRepository processedEventRepository;

    @BeforeEach
    void setUp() {
        processedEventRepository.deleteAll();
    }

    @Test
    void shouldProcessOrderCreatedEvent() throws Exception {
        var event = new OrderCreatedEvent(
                "corr-123",
                new OrderCreatedEvent.OrderPayload() {{
                    setOrderId(1L);
                    setUserId(42L);
                    setTotalAmount(BigDecimal.valueOf(100));
                }}
        );

        kafkaTemplate.send("order.created", event).get(5, TimeUnit.SECONDS);

        await().atMost(10, TimeUnit.SECONDS)
            .untilAsserted(() ->
                assertThat(processedEventRepository
                    .existsByEventIdAndConsumerGroup(event.getEventId(), "ecommerce-order-group"))
                    .isTrue()
            );
    }
}
```

### Awaitility

The `awaitility` library handles asynchronous assertions for Kafka consumers:

```java
<dependency>
    <groupId>org.awaitility</groupId>
    <artifactId>awaitility</artifactId>
    <version>${awaitility.version}</version>
    <scope>test</scope>
</dependency>
```

### What to Test for Kafka
- Event publishing (producer sends expected message to correct topic)
- Event consumption (consumer processes message and marks as processed)
- Idempotency (duplicate events are skipped)
- Dead-letter topic routing (failed messages end up in DLQ)
- Serialization/deserialization (JSON ↔ Java object)
- Manual acknowledgment (messages are committed after processing)

## 5. Security Test Strategy

### Auth0 / JWT Testing

```java
@WebMvcTest(controllers = CheckoutController.class)
@AutoConfigureMockMvc(addFilters = false)
class CheckoutControllerSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturn401WhenNotAuthenticated() throws Exception {
        mockMvc.perform(post("/api/v1/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(authorities = "create:checkout")
    void shouldAllowCheckoutWithCorrectPermission() throws Exception {
        mockMvc.perform(post("/api/v1/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"paymentMethod\": \"CREDIT_CARD\"}")
                .header("X-Correlation-Id", "test-corr-id"))
            .andExpect(status().isCreated());
    }

    @Test
    @WithMockUser(authorities = "read:products")
    void shouldRejectCheckoutWithoutPermission() throws Exception {
        mockMvc.perform(post("/api/v1/checkout")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"paymentMethod\": \"CREDIT_CARD\"}"))
            .andExpect(status().isForbidden());
    }
}
```

### Security Test Scenarios
- Anonymous access to public endpoints (products list, health)
- Authenticated access to protected endpoints
- Role-based access (CUSTOMER cannot access admin endpoints)
- Permission-based access (read:products vs create:products)
- Resource ownership (user can only access own orders)
- Rate limiting (exceeding limit returns 429)
- CORS (requests from disallowed origins are rejected)

## 6. Concurrency Test Strategy

### Optimistic Locking Tests

```java
@SpringBootTest
class ProductConcurrencyTest {

    @Autowired
    private ProductRepository productRepository;

    @Test
    void shouldThrowOptimisticLockOnConcurrentStockUpdate() throws Exception {
        Product product = productRepository.findById(1L).orElseThrow();

        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch latch = new CountDownLatch(1);

        Callable<Void> decrement = () -> {
            latch.await();
            Product p = productRepository.findById(1L).orElseThrow();
            p.decrementStock(1);
            productRepository.save(p);
            return null;
        };

        List<Future<Void>> futures = executor.invokeAll(List.of(decrement, decrement));
        latch.countDown();

        assertThatThrownBy(() -> futures.get(0).get())
            .hasCauseInstanceOf(OptimisticLockException.class);
    }
}
```

### Idempotency Concurrency

```java
@Test
void shouldRejectConcurrentDuplicateCheckouts() throws Exception {
    // Use the IdempotencyStore directly
    String key = "concurrent-test-key";
    assertThat(idempotencyStore.tryAcquire(key, Instant.now().plusSeconds(3600))).isTrue();
    assertThat(idempotencyStore.tryAcquire(key, Instant.now().plusSeconds(3600))).isFalse();
}
```

### What to Test for Concurrency
- Multiple simultaneous stock decrements (optimistic locking)
- Concurrent checkout with same idempotency key (only one succeeds)
- Kafka consumer concurrency (multiple consumer threads processing same event)
- Cart modification during concurrent requests
- Database deadlock scenarios (SELECT ... FOR UPDATE ordering)

## 7. Failure Scenario Test Strategy

### Test Scenarios

| Scenario | How to Test | Expected Behavior |
|----------|-------------|-------------------|
| Database down | Stop PostgreSQL container | Actuator readiness probe fails, pod removed from service |
| Kafka unavailable | Stop Kafka container | Outbox accumulates unpublished events, published when Kafka is back |
| Redis down | Stop Redis container | CartCache falls back to database query (degraded mode) |
| Auth0 unreachable | Block Auth0 JWKS endpoint | Token validation fails, unauthenticated requests rejected |
| Payment provider failure | Return failure from PaymentStrategy | PaymentDeclinedEvent published, order marked FAILED |
| Insufficient stock | Order more than available | InsufficientStockException, 409 returned |
| Duplicate idempotency key | Send same key twice | Second request returns 409 CONFLICT |
| Malformed JWT token | Send invalid token | 401 Unauthorized with invalid_token error |
| Rate limit exceeded | Send >100 req/min | 429 Too Many Requests |
| Outbox publisher failure | Simulate Kafka send error | Outbox stays unpublished, retried on next poll |

### Chaos Engineering

For production resilience testing, consider:
- **Pod deletion**: `kubectl delete pod -n ecommerce -l app=ecommerce-app` — verify HPA replaces it
- **Network latency**: Inject latency between app and database using Istio or Linkerd
- **Resource exhaustion**: Set lower resource limits and verify OOM handling
- **Kafka partition leader failure**: Kill Kafka pod and verify consumer rebalance

### Test Teardown

All integration tests must properly clean up resources:

```java
@AfterEach
void tearDown() {
    // Clean database tables
    processedEventRepository.deleteAll();
    outboxEventRepository.deleteAll();
    orderRepository.deleteAll();
    // Reset authentication context
    SecurityContextHolder.clearContext();
}
```

## Test Dependencies

| Dependency | Version | Purpose |
|-----------|---------|---------|
| `spring-boot-starter-test` | 3.4.4 | JUnit 5, Mockito, AssertJ, MockMvc |
| `spring-security-test` | 3.4.4 | `@WithMockUser`, Security mock support |
| `spring-kafka-test` | 3.4.4 | Kafka test utilities |
| `testcontainers` | 1.20.4 | Container lifecycle management |
| `testcontainers-postgresql` | 1.20.4 | PostgreSQL test containers |
| `testcontainers-kafka` | 1.20.4 | Kafka test containers |
| `testcontainers-junit-jupiter` | 1.20.4 | JUnit 5 integration |
| `awaitility` | 4.2.2 | Async operation assertions |

## Running Tests

```bash
# Run all tests
./mvnw test

# Run unit tests only (exclude integration tests)
./mvnw test -Dtest="*Test,*UnitTest" -DfailIfNoTests=false

# Run integration tests only
./mvnw test -Dtest="*IntegrationTest" -DfailIfNoTests=false

# Run specific test class
./mvnw test -Dtest=OrderServiceTest

# Run with coverage report (requires JaCoCo plugin)
./mvnw verify

# Run tests without Testcontainers (if you have local services)
./mvnw test -Dtest-containers.enabled=false
```

## CI/CD Integration

In CI pipelines (GitHub Actions, GitLab CI, Jenkins):
1. **Unit tests** run on every push (fast, < 2 min)
2. **Integration tests** run on PR to main (slower, < 8 min)
3. **Security tests** run weekly or on dependency update
4. **Contract tests** run on API changes
5. **Testcontainers reuse** enabled via `~/.testcontainers.properties` (`testcontainers.reuse.enable=true`)
