# LaptopHub — Backend Engineering Implementation Guide

**Version:** 1.0 • **Status:** Proposed implementation baseline, not implemented or verified • **Architecture:** Modular monolith, layered within modules • **Platform:** Java 21, Spring Boot, PostgreSQL, REST, JWT • **Currency:** LKR

## 0. How to use this guide

This is a build sequence and coding contract, not a finished application. Complete one phase, run its tests, commit, open a pull request, and proceed only after its exit gate passes. Do not create empty classes just to match a tree. Examples are illustrative unless explicitly described as commands; adapt imports and dependency versions to the selected Spring Boot release. Do not copy production credentials into examples or run tests against production.

### Source reconciliation

- **A — All Development Phase.txt**, lines 1–125: seven SDLC phases, 53 tasks and 46 optimization checklist items. The exported status is 4/53 tasks and 0/46 optimizations; it is not evidence of current implementation.
- **B — Prompt Make for Backend.txt**, lines 1–601: project tree, 18 modules, provisional migrations and 16 backend phases; lines 658–1050: optimization catalogue; lines 1057–1070: role permissions.
- **C — LaptopHub_UML_and_Design_Diagrams(1).md**, sections 1–15: confirmed scope, architecture, ER model, workflows and unresolved policies. Earlier SRS in this conversation is used only as an additional requirements cross-check (FR-001–076, NFR-001–015, BR-001–018).
- This guide preserves the source scope, but adds recommended contracts, security, migration changes and operational gates. These are proposals, not stakeholder approvals. No implementation repository was supplied; no build, database or benchmark has been executed.

### Confirmed business rules (C §1, §13)

Single vendor; new laptops only; Sri Lanka delivery; LKR; COD only; account required before ordering; multiple items per order; location-based delivery charges; cancellation before shipment; seven-day return request window subject to eligibility; manufacturer warranty. Guests browse/search; customers own their resources; administrators manage the store; delivery staff access assigned deliveries and confirm actual cash collection. No online gateway or microservices.

### Decisions to approve before affected migrations or functionality

| ID | Open issue | Recommended baseline (not confirmed) | Blocks |
|---|---|---|---|
| D01 | Roles | One role/account; preserve roles and user_roles tables with unique user_id; staff provisioned by admin | auth |
| D02 | Specs: SRS 1:1 vs UML key/value 1:N | Typed 1:1 specification row for RAM/storage/processor and other filterable fields; optional extras JSONB | catalogue |
| D03 | Reservation timing | Reserve at order placement in same transaction; expire only unconfirmed orders after configured SLA; consume at shipment | inventory/order |
| D04 | Delivery zone fees | District-based configured table; no invented fees; reject unconfigured destinations | checkout |
| D05 | Rejection/retry | Pre-shipment rejection uses CANCELLED with reason; failed delivery retries tracked; terminal failure only after approved resolution | delivery |
| D06 | COD reconciliation | Record collection actor/time/amount separately from store cash handover; define reconciliation process | payment |
| D07 | Returns/refunds | Seven days from delivery, exact cutoff and eligibility approved; inspection before restock; refund never exceeds collected cash | returns |
| D08 | Warranty | Snapshot manufacturer terms and duration at purchase; define claim procedure and start date | warranty |
| D09 | Reviews | One review per customer/product after delivered purchase | reviews |
| D10 | Notifications | In-app + email; SMS optional; provider and consent rules TBD | notification |
| D11 | Phone verification, quantity limits, tax/invoice policy | Explicitly approve before production; configurable limits and verified contact if required | auth/checkout/invoice |
| D12 | Payment terminal states | PENDING on retry; add CANCELLED for unpaid cancellation, FAILED for terminal noncollection, REFUNDED only after full refund; partial refunds separate ledger | payment |
| D13 | Cart guest behavior | Server cart requires customer login; optionally local UI-only guest cart; no guest checkout | cart |
| D14 | Delivery/order naming | Separate order lifecycle and delivery lifecycle; map IN_TRANSIT to OUT_FOR_DELIVERY; preserve history | delivery |
| D15 | Hosting, storage, email, retention, legal policies | Select providers and approve retention, tax, warranty/return terms and recovery targets | release |

Record approvals in `docs/architecture/adr/`; update SRS, ERD, API and tests together. Unapproved features stay disabled or use local test-only data. Do not represent the above as finalized requirements.

## 1. Architecture and module boundaries

```mermaid
flowchart TD
  React[React customer / admin / staff] -->|HTTPS JSON| Security[Spring Security]
  Security --> API[REST controllers]
  subgraph Monolith[One Spring Boot application]
    API --> Services[Module services and public contracts]
    Services --> Repo[Module-owned repositories]
    Services --> Events[Durable events / outbox]
  end
  Repo --> DB[(One PostgreSQL database)]
  Events --> DB
  Events --> Worker[Bounded worker]
  Worker --> External[Email / object storage]
```

Use constructor injection, DTOs at boundaries, domain invariants in entities/services, transactions in public application service methods and repositories for persistence. Controllers never access repositories directly. Cross-module calls use public contracts, not another module's entity/repository. Keep cross-module relationships as scalar IDs plus database FKs. Avoid bidirectional JPA graphs and circular dependencies. Shared code is infrastructure only; no dumping ground for business rules. One deployable JAR, one database, no internal HTTP calls. Use ArchUnit tests initially; optionally Spring Modulith with compatible BOM, named interfaces and module verification. If using Modulith, expose root package or explicitly named `api`/`event` interfaces; account for infrastructure packages in verification. Choose one durable event mechanism, not two competing ones.

### Dependency direction (caller → dependency)

| Module | Allowed business dependencies |
|---|---|
| auth | user |
| address | user |
| product | category, brand, inventory (availability read only) |
| inventory | none at Java level; product FK only; product creation orchestrates inventory initialization |
| cart | product, inventory |
| payment | none at Java level; receives authoritative order amount from order |
| delivery | user; delivery zone lookup and delivery state operations; no call back into order |
| order | cart, product, inventory, address, payment, delivery |
| review | order, product |
| warranty | order, product |
| returns | order, payment, inventory |
| invoice | order, payment |
| notification | public events, user |
| report | public read contracts or explicitly approved read-only SQL projections |
| audit | shared audit contract; no dependency back to callers |
| user, category, brand | no business dependencies |

Order module owns orchestration of shipment and delivery completion; HTTP delivery actions route to an order-owned fulfillment facade (controller can live in order with `/deliveries` URL). Delivery module does not call OrderService, eliminating the cycle. Returns module asks order API to record approved return outcomes; order does not depend on returns. Security depends on a public account lookup, not auth's internals; keep shared principal types independent. Critical audit writes participate in the same transaction via a narrow audit API; asynchronous event audit is acceptable only for noncritical telemetry.

## 2. Full folder structure

The next trees reproduce source B as a starting point; corrections immediately below are normative for this proposed guide.

```text
laptophub-backend/
│
├── .github/
│   └── workflows/
│       └── ci.yml
│
├── .mvn/
│   └── wrapper/
│
├── docs/
│   ├── architecture/
│   ├── database/
│   ├── api/
│   └── requirements/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── laptophub/
│   │   │           │
│   │   │           ├── LaptopHubApplication.java
│   │   │           │
│   │   │           ├── config/
│   │   │           ├── security/
│   │   │           ├── common/
│   │   │           ├── exception/
│   │   │           │
│   │   │           ├── auth/
│   │   │           ├── user/
│   │   │           ├── address/
│   │   │           ├── product/
│   │   │           ├── category/
│   │   │           ├── brand/
│   │   │           ├── inventory/
│   │   │           ├── cart/
│   │   │           ├── order/
│   │   │           ├── payment/
│   │   │           ├── delivery/
│   │   │           ├── review/
│   │   │           ├── notification/
│   │   │           ├── warranty/
│   │   │           ├── returns/
│   │   │           ├── invoice/
│   │   │           ├── report/
│   │   │           └── audit/
│   │   │
│   │   └── resources/
│   │       ├── db/
│   │       │   └── migration/
│   │       ├── templates/
│   │       ├── application.yml
│   │       ├── application-local.yml
│   │       ├── application-dev.yml
│   │       └── application-prod.yml
│   │
│   └── test/
│       ├── java/
│       │   └── com/laptophub/
│       └── resources/
│           └── application-test.yml
│
├── postman/
├── scripts/
├── .env.example
├── .gitignore
├── .dockerignore
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

```text
config/
├── CorsConfig.java
├── OpenApiConfig.java
├── JpaConfig.java
├── JacksonConfig.java
└── AsyncConfig.java
```

```text
security/
security/
├── SecurityConfig.java
├── JwtAuthenticationFilter.java
├── JwtService.java
├── CustomUserDetails.java
├── CustomUserDetailsService.java
├── CustomAuthenticationEntryPoint.java
└── CustomAccessDeniedHandler.java
```

```text
common/
common/
├── dto/
│   ├── ApiResponse.java
│   └── PageResponse.java
├── entity/
│   └── BaseEntity.java
├── validation/
├── constants/
└── util/
```

```text
exception/
exception/
├── GlobalExceptionHandler.java
├── ResourceNotFoundException.java
├── BusinessException.java
├── DuplicateResourceException.java
├── ForbiddenException.java
├── ConflictException.java
└── ErrorResponse.java
```

```text
3. Business module structure
Each business module follows its own layered architecture.
module/
├── api/
├── controller/
├── service/
├── repository/
├── entity/
├── dto/
│   ├── request/
│   └── response/
├── mapper/
├── enums/
├── event/
├── exception/
└── package-info.java
```

### Module 01 — Authentication

```text
auth/
├── controller/
│   └── AuthController.java
├── service/
│   └── AuthService.java
├── entity/
│   ├── RefreshToken.java
│   └── PasswordResetToken.java
├── repository/
│   ├── RefreshTokenRepository.java
│   └── PasswordResetTokenRepository.java
└── dto/
    ├── request/
    │   ├── RegisterRequest.java
    │   ├── LoginRequest.java
    │   ├── RefreshTokenRequest.java
    │   ├── ForgotPasswordRequest.java
    │   └── ResetPasswordRequest.java
    └── response/
        └── AuthResponse.java
```

### Module 02 — User Management

```text
user/
├── api/
│   └── UserModuleApi.java
├── controller/
│   ├── UserController.java
│   └── AdminUserController.java
├── service/
│   └── UserService.java
├── repository/
│   ├── UserRepository.java
│   └── RoleRepository.java
├── entity/
│   ├── User.java
│   └── Role.java
├── dto/
├── mapper/
│   └── UserMapper.java
└── enums/
    ├── RoleType.java
    └── UserStatus.java
```

### Module 03 — Address Management

```text
address/
├── api/
│   └── AddressModuleApi.java
├── controller/
│   └── AddressController.java
├── service/
│   └── AddressService.java
├── repository/
│   └── AddressRepository.java
├── entity/
│   └── Address.java
├── dto/
└── mapper/
```

### Module 04 — Product Management

```text
product/
├── api/
│   └── ProductModuleApi.java
├── controller/
│   ├── ProductController.java
│   └── AdminProductController.java
├── service/
│   ├── ProductService.java
│   ├── ProductSearchService.java
│   └── ProductImageService.java
├── repository/
│   ├── ProductRepository.java
│   ├── ProductImageRepository.java
│   └── ProductSpecificationRepository.java
├── entity/
│   ├── Product.java
│   ├── ProductImage.java
│   └── ProductSpecification.java
├── specification/
│   └── ProductSearchSpecification.java
├── dto/
├── mapper/
└── enums/
```

### Module 05 — Category Management

```text
category/
├── api/
├── controller/
│   └── CategoryController.java
├── service/
│   └── CategoryService.java
├── repository/
│   └── CategoryRepository.java
├── entity/
│   └── Category.java
├── dto/
└── mapper/
```

### Module 06 — Brand Management

```text
brand/
├── api/
├── controller/
│   └── BrandController.java
├── service/
│   └── BrandService.java
├── repository/
│   └── BrandRepository.java
├── entity/
│   └── Brand.java
├── dto/
└── mapper/
```

### Module 07 — Inventory Management

```text
inventory/
├── api/
│   └── InventoryModuleApi.java
├── controller/
│   └── InventoryController.java
├── service/
│   ├── InventoryService.java
│   └── StockReservationService.java
├── repository/
│   ├── InventoryRepository.java
│   └── InventoryTransactionRepository.java
├── entity/
│   ├── Inventory.java
│   └── InventoryTransaction.java
├── dto/
├── mapper/
├── event/
│   └── LowStockEvent.java
└── enums/
    └── StockTransactionType.java
```

### Module 08 — Shopping Cart

```text
cart/
├── api/
│   └── CartModuleApi.java
├── controller/
│   └── CartController.java
├── service/
│   └── CartService.java
├── repository/
│   ├── CartRepository.java
│   └── CartItemRepository.java
├── entity/
│   ├── Cart.java
│   └── CartItem.java
├── dto/
└── mapper/
```

### Module 09 — Order Management

```text
order/
├── api/
│   └── OrderModuleApi.java
├── controller/
│   ├── OrderController.java
│   └── AdminOrderController.java
├── service/
│   ├── OrderService.java
│   ├── CheckoutService.java
│   ├── OrderCancellationService.java
│   └── OrderStatusService.java
├── repository/
│   ├── OrderRepository.java
│   ├── OrderItemRepository.java
│   └── OrderStatusHistoryRepository.java
├── entity/
│   ├── Order.java
│   ├── OrderItem.java
│   ├── OrderAddressSnapshot.java
│   └── OrderStatusHistory.java
├── dto/
├── mapper/
├── event/
│   ├── OrderPlacedEvent.java
│   ├── OrderCancelledEvent.java
│   └── OrderStatusChangedEvent.java
└── enums/
    └── OrderStatus.java
```

### Module 10 — COD Payment Management

```text
payment/
├── api/
│   └── PaymentModuleApi.java
├── controller/
│   └── PaymentController.java
├── service/
│   ├── PaymentService.java
│   └── CodPaymentService.java
├── repository/
│   └── PaymentRepository.java
├── entity/
│   └── Payment.java
├── dto/
├── mapper/
├── event/
│   └── PaymentCollectedEvent.java
└── enums/
    ├── PaymentMethod.java
    └── PaymentStatus.java
```

### Module 11 — Delivery Management

```text
delivery/
├── api/
│   └── DeliveryModuleApi.java
├── controller/
│   ├── DeliveryController.java
│   └── AdminDeliveryController.java
├── service/
│   ├── DeliveryService.java
│   ├── DeliveryFeeService.java
│   ├── DeliveryTrackingService.java
│   └── DeliveryAssignmentService.java
├── repository/
│   ├── DeliveryRepository.java
│   ├── DeliveryTrackingRepository.java
│   └── DeliveryZoneRepository.java
├── entity/
│   ├── Delivery.java
│   ├── DeliveryTracking.java
│   └── DeliveryZone.java
├── dto/
├── mapper/
├── event/
│   ├── DeliveryCompletedEvent.java
│   └── DeliveryFailedEvent.java
└── enums/
    └── DeliveryStatus.java
```

### Module 12 — Reviews and Ratings

```text
review/
├── controller/
│   └── ReviewController.java
├── service/
│   └── ReviewService.java
├── repository/
│   └── ReviewRepository.java
├── entity/
│   └── Review.java
├── dto/
├── mapper/
└── enums/
    └── ReviewStatus.java
```

### Module 13 — Notifications

```text
notification/
├── api/
├── controller/
│   └── NotificationController.java
├── service/
│   ├── NotificationService.java
│   └── EmailNotificationService.java
├── repository/
│   └── NotificationRepository.java
├── entity/
│   └── Notification.java
├── listener/
│   ├── OrderEventListener.java
│   ├── InventoryEventListener.java
│   └── DeliveryEventListener.java
├── provider/
│   └── EmailProvider.java
├── dto/
└── enums/
    ├── NotificationType.java
    ├── NotificationChannel.java
    └── NotificationStatus.java
```

### Module 14 — Warranty Management

```text
warranty/
├── controller/
│   └── WarrantyController.java
├── service/
│   └── WarrantyService.java
├── repository/
│   ├── WarrantyRepository.java
│   └── WarrantyClaimRepository.java
├── entity/
│   ├── Warranty.java
│   └── WarrantyClaim.java
├── dto/
├── mapper/
└── enums/
    └── WarrantyClaimStatus.java
```

### Module 15 — Return and Refund Management

```text
returns/
├── controller/
│   └── ReturnController.java
├── service/
│   ├── ReturnService.java
│   └── RefundService.java
├── repository/
│   ├── ReturnRepository.java
│   └── RefundRepository.java
├── entity/
│   ├── ReturnRequest.java
│   ├── ReturnItem.java
│   └── Refund.java
├── dto/
├── mapper/
└── enums/
    ├── ReturnStatus.java
    └── RefundStatus.java

```

### Module 16 — Invoice Management

```text
invoice/
├── controller/
│   └── InvoiceController.java
├── service/
│   ├── InvoiceService.java
│   └── InvoicePdfService.java
├── repository/
│   └── InvoiceRepository.java
├── entity/
│   └── Invoice.java
├── dto/
└── mapper/
```

### Module 17 — Dashboard and Reports

```text
report/
├── controller/
│   ├── DashboardController.java
│   └── ReportController.java
├── service/
│   ├── DashboardService.java
│   ├── SalesReportService.java
│   ├── OrderReportService.java
│   ├── InventoryReportService.java
│   └── DeliveryReportService.java
├── repository/
│   └── ReportQueryRepository.java
├── projection/
└── dto/
```

### Module 18 — Audit Management

```text
audit/
├── api/
│   └── AuditModuleApi.java
├── controller/
│   └── AuditLogController.java
├── service/
│   └── AuditService.java
├── repository/
│   └── AuditLogRepository.java
├── entity/
│   └── AuditLog.java
├── dto/
├── listener/
└── enums/
    └── AuditAction.java
```

### 6. Testing folder structure

```text
src/test/java/com/laptophub/
├── architecture/
│   └── ModuleArchitectureTest.java
├── config/
├── security/
├── auth/
├── user/
├── address/
├── product/
├── category/
├── brand/
├── inventory/
├── cart/
├── order/
├── payment/
├── delivery/
├── review/
├── notification/
├── warranty/
├── returns/
├── invoice/
├── report/
├── audit/
└── integration/
```

### Required refinements to the source trees

- Replace custom `JwtAuthenticationFilter` with Spring Security OAuth2 resource server JWT validation; keep a token issuer service and validated properties. Add refresh token rotation, reset/email verification token services, login throttling and security handlers.
- Add `package-info.java` and public API DTOs only for modules with consumers; use `internal/` for implementation packages or enforce existing subpackage visibility with ArchUnit. Do not expose JPA entities.
- Add `order/service/FulfillmentService.java`, `order/controller/FulfillmentController.java`, `order/entity/IdempotencyRecord.java`, `inventory/entity/StockReservation.java`, `notification/internal/OutboxWorker.java` (or equivalent Modulith durable publication), `payment/entity/CashReconciliation.java`, and security architecture tests.
- Rename return entity to `ProductReturn` to avoid confusion with a request DTO. Add image storage adapter under product, fake adapters for tests, and `docs/architecture/adr`, `docs/runbooks`, `scripts/load`, `postman/` collections, `.github/dependabot.yml`, optional CodeQL workflow.
- `config`, `common`, `security`, `exception` are infrastructure. Do not create empty `mapper`, `event`, `api` folders for modules that do not need them. No generic base service/repository unless genuine repetition warrants it.

## 3. Technology selection and setup prerequisites

| Technology | Where / why | Adoption |
|---|---|---|
| Java 21 LTS, Maven Wrapper | language, reproducible builds | foundation |
| Spring Boot Web MVC, Jackson | HTTP JSON REST | foundation |
| Spring Boot Validation | Jakarta Bean Validation | foundation |
| PostgreSQL + JDBC driver | authoritative persistent data | foundation |
| Spring Data JPA, Hibernate, HikariCP | persistence, pooling | foundation |
| Flyway + PostgreSQL Flyway support | versioned migrations | foundation |
| Spring Security, OAuth2 Resource Server / JOSE | JWT validation and RBAC | foundation/auth |
| Spring Boot Actuator, Micrometer | health and metrics | foundation |
| JUnit, Mockito, MockMvc, Spring Security Test, Testcontainers PostgreSQL | tests | every phase |
| ArchUnit | enforce boundaries | foundation |
| SpringDoc OpenAPI | API contract | foundation |
| MapStruct | compile-time mapping; optional manual mapping for simple DTOs | catalogue onward |
| Spring Cache + Caffeine | bounded local public lookup cache | catalogue |
| Bucket4j or gateway limiter | auth and endpoint rate limits | auth |
| PostgreSQL pg_trgm/GIN/FTS | measured catalogue search improvement | search |
| Spring events + durable outbox or Spring Modulith | notifications/reliable side effects | orders |
| Spring Mail / provider adapter | email, reset and confirmation | auth/notification |
| S3-compatible storage SDK | product images/private PDFs | product/invoice |
| PDF library (license reviewed) | invoices | invoice |
| JaCoCo, Checkstyle, SpotBugs, optional SonarQube | quality | CI |
| k6 or JMeter, OWASP ZAP | load and security tests | release |
| Docker, Compose, GitHub Actions | reproducibility and release | foundation/release |
| Prometheus, Grafana, optional OpenTelemetry | monitoring | release |
| Redis, Elasticsearch, RabbitMQ, Kafka, Spring Batch, replicas, partitions, Kubernetes, native images | only on demonstrated need | deferred |

Select a maintained Spring Boot release from https://start.spring.io/ compatible with Java 21. Use Maven BOM/dependency management; verify SpringDoc, Modulith, MapStruct, Bucket4j and Testcontainers compatibility from official docs, pin tested versions, never use `LATEST` or snapshot releases in production. This guide does not assert current release numbers. Use starters generated by Initializr (artifact names may differ between major Boot versions). Add dependencies only as a phase needs them. Do not mix `javax.persistence` with modern `jakarta.persistence`.

## 4. Phase 00 — Requirements and technical design (SDLC 1–2)

1. Confirm D01–D15; write ADRs with alternatives, decision, consequences and owner.
2. Update SRS/ERD, use cases, state machines, sequence diagrams, API contracts and threat model. Map FR IDs to tests. Preserve roles and scope from C.
3. Design database constraints, indexes, retention, transaction boundaries and module dependencies before SQL. Agree frontend authentication and error contract.
4. Define load profile, test dataset and service objectives. SRS says common API requests within 2 seconds under defined normal load and 99.5% monthly availability; define percentile, window, exclusions and workload before claiming compliance.
5. Exit: reviewed ERD, endpoint inventory, approved decisions for next phase, documented unresolved blockers. Do not wait on returns policy to implement a local health endpoint.

## 5. Phase 01 — Project initialization and health (SDLC 3)

1. Install JDK 21, Git, IntelliJ, Docker Desktop/engine, PostgreSQL client and Postman. On Windows PowerShell check:

```powershell
java -version
git --version
docker version
```

2. Generate Maven Spring Boot project: group `com.laptophub`, artifact `laptophub-backend`, package `com.laptophub`, Java 21, JAR. Select Web, Data JPA, Validation, PostgreSQL Driver, Flyway, Actuator, Security and test dependencies. Unzip and open root containing `pom.xml`. Create GitHub repository without exposing secrets.
3. Add `.gitignore` for `.env`, `target/`, `.idea/`, logs, local secret overrides; commit `.env.example` with placeholders only. Never commit database dumps, tokens, signing keys or IDE credentials. Maven Wrapper is committed.
4. Create local database with Docker or existing local PostgreSQL, not both on same port. Example Compose (PostgreSQL 17 is an example major, pin approved patch/digest for production):

```yaml
services:
  postgres:
    image: postgres:17
    environment:
      POSTGRES_DB: laptophub_local
      POSTGRES_USER: laptophub_local
      POSTGRES_PASSWORD: ${LOCAL_DB_PASSWORD:?set LOCAL_DB_PASSWORD}
    ports:
      - "127.0.0.1:5433:5432"
    volumes:
      - laptop_pg:/var/lib/postgresql/data
volumes:
  laptop_pg:
```

```powershell
$env:LOCAL_DB_PASSWORD = '<local-only-password>'
docker compose up -d postgres
$env:DB_URL = 'jdbc:postgresql://localhost:5433/laptophub_local'
$env:DB_USERNAME = 'laptophub_local'
$env:DB_PASSWORD = $env:LOCAL_DB_PASSWORD
$env:SPRING_PROFILES_ACTIVE = 'local'
.\mvnw.cmd -v
.\mvnw.cmd spring-boot:run
```

Spring Boot does not automatically load arbitrary `.env` files; set environment variables or use an explicitly configured loader. Compose and Spring process environments are distinct. Do not use `docker compose down -v` unless intentionally deleting disposable local data. Configure a minimal allowlist for health even before authentication exists; deny everything else. Use Actuator `/actuator/health` instead of a redundant controller; if a public `/api/v1/health` is required, return only a shallow liveness status. Check `Invoke-RestMethod http://localhost:8080/actuator/health` for `UP`. A DB readiness check is not the same as liveness.
5. Create test profile using disposable Testcontainers PostgreSQL; no production environment fallback. Initial migration may create an application schema or the first approved identity tables. CI runs `./mvnw -B verify` on Linux and ` .\mvnw.cmd clean verify` on Windows (without leading space). Use Maven Failsafe for `*IT` if configured; ensure tests are actually discovered.
6. Exit: clean checkout builds, health succeeds, DB startup/migration succeeds, unknown endpoints denied, test DB isolated, first CI passes. Commit `chore: initialize backend foundation`.

## 6. Phase 02 — Configuration, common contracts, architecture and exceptions

Create configuration properties with validation; constructor injection; `ProblemDetail` errors; request IDs; Jackson DTO mapping; CORS allowlist; architecture tests; OpenAPI local/dev only. Do not make errors expose stack traces, SQL, tokens or account existence. Use RFC 9457-style `application/problem+json` with `type`, `title`, `status`, `detail`, `instance`, `code`, `traceId`, optional field errors. Filter-chain errors require their own handlers. HTTP 400 validation, 401 unauthenticated, 403 wrong role, 404 unknown or hidden owned resource, 409 state/stock/idempotency conflict, 429 throttled with Retry-After, 500 generic, 503 dependency unavailable. Return 201 + Location for creation; 204 for successful no-body actions. Prefer stable custom page DTO instead of serializing Spring Page internals.

### Initial application.yml (tune with evidence)

```yaml
spring:
  application:
    name: laptophub
  datasource:
    url: ${DB_URL}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    hikari:
      maximum-pool-size: 10
      minimum-idle: 2
      connection-timeout: 30000
  jpa:
    open-in-view: false
    show-sql: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        jdbc:
          batch_size: 25
        order_inserts: true
        order_updates: true
  flyway:
    enabled: true
  data:
    web:
      pageable:
        default-page-size: 20
        max-page-size: 100
  servlet:
    multipart:
      max-file-size: 5MB
      max-request-size: 20MB
  cache:
    type: caffeine
    caffeine:
      spec: maximumSize=1000,expireAfterWrite=10m
server:
  port: 8080
  compression:
    enabled: true
    min-response-size: 2048
    mime-types: application/json,text/plain
  shutdown: graceful
management:
  endpoints:
    web:
      exposure:
        include: health,info,metrics
  endpoint:
    health:
      show-details: never
```

Add cache settings only once dependency and `@EnableCaching` exist. Restrict metrics/info to operations network or admin; production management port/private ingress preferred. Separate local/dev/prod profiles, credentials injected. Set bounded connection, query, outbound connect/read and transaction timeouts based on workload; Hikari connection-timeout is only pool acquisition. Apply reverse-proxy body/header limits; multipart settings alone do not cap JSON. Set pool size against total DB budget across all replicas/workers. Keep UTC instants and format Asia/Colombo for business display. No `ddl-auto=update` or `create-drop` for persistent environments.

Exit: invalid DTO returns 400 with safe body; no leaked secrets; architecture tests reject cross-module repositories; pagination bounds enforced; configuration fails fast if mandatory production secrets missing.

## 7. Database migration plan (apply incrementally)

The source B migration list puts auth tokens last, although auth needs them first. The proposed corrected order below is for a new database only. Once applied, do not renumber or edit migrations; add forward migrations. Use `bigint generated by default as identity` or pooled sequences consistently; choose sequences for entities that require efficient insert batching. Use `numeric(14,2)` for LKR, `timestamptz` for timestamps, `varchar` with constraints for states, explicit FK indexes, `NOT NULL` and check constraints. Use `BigDecimal`, `Instant`, enum string mapping and `@Version` where appropriate. No blanket cascade remove; soft deactivate products/users and preserve order records.

| Migration | Tables / essential columns and constraints | Phase |
|---|---|---|
| V1__users_roles | users(id, normalized email unique, password_hash, full_name, phone, status, credential_version, verified_at, timestamps); roles(name unique); user_roles(user_id,role_id PK pair; D01 unique user_id); seed role names only | 03 |
| V2__auth_tokens | refresh_tokens(user_id,token_hash unique,family_id,expires_at,used_at,revoked_at); password_reset_tokens, email_verification_tokens (hash unique, expiry, used_at) | 03 |
| V3__audit_logs | audit_logs(actor_id,action,resource_type,resource_id,occurred_at,request_id,safe_metadata); append-only permissions | 03 |
| V4__addresses | user_addresses(user_id,recipient,phone,address lines,city,district,province,postal_code,country,default flag); one default per user via partial unique index | 04 |
| V5__catalog_taxonomy | categories, brands (normalized name unique,active,version) | 05 |
| V6__products | products(sku unique, brand_id,category_id,name,model,description,price positive,active,version,created_at); product_images(product_id,storage_key,display_order,primary_image); product_specifications(product_id unique,processor,ram_gb,storage_gb,storage_type,gpu,display_size,resolution,os,battery,warranty_months) subject to D02 | 06 |
| V7__inventory | inventory(product_id unique,quantity_available >=0,quantity_reserved >=0,version); inventory_transactions(inventory_id,type,quantity positive,reference,actor_id,created_at) | 07 |
| V8__carts | carts(user_id unique,version,timestamps); cart_items(cart_id,product_id,quantity >0,unique pair) | 08 |
| V9__delivery_zones | delivery_zones(code unique,district unique or approved zone mapping,fee >=0,active,version) | 09 |
| V10__orders | orders(order_number unique,user_id,status,subtotal,delivery_fee,total_amount,placed_at,version); order_items(order_id,product_id,name/sku/unit_price snapshots,quantity,line_total,warranty snapshot); order_address_snapshots(order_id unique,immutable address fields); order_status_history(order_id,from_status,to_status,actor_id,reason,occurred_at); idempotency_records(user_id,operation,key,request_hash,order_id,unique triple) | 10 |
| V11__reservations | stock_reservations(order_id,product_id,quantity positive,status,expires_at,unique pair); FK to order and product | 10 |
| V12__payments | payments(order_id unique,method COD,status,amount,collection fields,version); cash_reconciliations(payment_id,amount,actor,time,reference) | 10 |
| V13__outbox | outbox_events(event_id unique,type,payload,created_at,available_at,attempts,status,lease_until,last_error); event delivery dedupe | 10 |
| V14__deliveries | deliveries(order_id unique,staff_id,tracking_number unique,status,attempt_count,version,assigned_at,delivered_at); delivery_tracking(delivery_id,status,reason,actor_id,occurred_at) | 11 |
| V15__reviews | reviews(user_id,product_id,order_item_id,rating 1–5,comment,status,created_at,unique user/product if D09 approved) | 12 |
| V16__notifications | notifications(user_id,event_id,type,title,message,read_at,created_at,unique recipient/event/type); notification_deliveries(channel,status,attempts,provider_ref,unique notification/channel) | 12 |
| V17__warranties | warranties(order_item_id,manufacturer,duration,starts_at,ends_at,terms_snapshot); warranty_claims(warranty_id,status,description,actor/time) | 13 |
| V18__returns_refunds | product_returns(order_id,status,requested_at,reason,version); return_items(return_id,order_item_id,quantity,inspection_result); refunds(return_id,payment_id,amount,status,reference,processed_by,processed_at) | 13 |
| V19__invoices | invoices(order_id,document_type,number unique,storage_key,issued_at,status,unique order/type as policy permits) | 14 |
| V20__report_indexes | only measured extra indexes or views | 15 |

Dependencies require product creation and inventory initialization to be enabled together once V7 exists; before that keep admin product create local-only or unavailable in release. Likewise order placement remains disabled until V10–V14 and all fulfillment contracts are tested; phase numbering is implementation order, not public rollout schedule. Use one database transaction manager. SQL cross-table rules (e.g. payment amount equals order total, cumulative refund <= collected) require transactional service enforcement with locks, not a PostgreSQL CHECK across tables. Add `CHECK(total_amount = subtotal + delivery_fee)` and `CHECK(line_total = unit_price * quantity)` with appropriate decimal precision and explicit rounding policy. Snapshot addresses and price/name/SKU; no FK to mutable address necessary for historical destination. Use migration test from empty DB and from previous release with realistic data. Never run Flyway clean on shared DB; keep clean disabled. Back up and test restoration before risky migrations.

### Example index design (apply with table creation or measured follow-up)

```sql
CREATE INDEX idx_orders_user_time ON orders(user_id, placed_at DESC, id DESC);
CREATE INDEX idx_orders_status_time ON orders(status, placed_at DESC, id DESC);
CREATE INDEX idx_products_active_brand_price ON products(brand_id, price, id) WHERE active;
CREATE INDEX idx_products_active_category_price ON products(category_id, price, id) WHERE active;
CREATE INDEX idx_delivery_staff_status ON deliveries(staff_id, status, id);
CREATE INDEX idx_notification_user_time ON notifications(user_id, created_at DESC, id DESC);
CREATE INDEX idx_audit_time ON audit_logs(occurred_at DESC, id DESC);
```

Add FK indexes for other frequent joins, unique constraints (which create indexes) and partial indexes for pending outbox work and expiring reservations. Avoid redundant indexes; every index costs storage and write time. Use `EXPLAIN (ANALYZE, BUFFERS)` for read queries on representative staging data; ANALYZE actually executes the statement, so never casually use it on production writes. For large live tables evaluate concurrent index creation in a nontransactional migration, with recovery plan.

## 8. Phase 03 — Authentication and security

**Files:** auth, user identity model, security configuration, audit foundation. Although user profile endpoints are phase 04, account/role persistence and public lookup are prerequisites now. **Technologies:** Spring Security, resource server JWT/JOSE, PasswordEncoder, Jakarta Validation, Bucket4j or equivalent, Testcontainers, Spring Security Test.

1. Create migrations V1–V3; seed CUSTOMER/ADMIN/DELIVERY_STAFF roles. Provision first admin via one-time protected operational process with external secret, no default password or public admin registration.
2. Implement `UserModuleApi` for account creation and credential lookup, normalized unique email, account status. Registration accepts name/email/phone/password only; server sets CUSTOMER. Hash passwords with Argon2id or tuned BCrypt (reject passwords above its byte limit rather than silently truncating); prefer Argon2id for long passphrases. Allow password managers; check compromised passwords where feasible. Never log or return hashes.
3. Build login via AuthenticationManager or equivalent framework-supported password verification; generic failure response; rate limit by account and trusted client IP, bounded temporary lockout/backoff, avoid permanent lockout DoS. Enforce admin MFA before production. Choose MFA and verification provider in ADR, no fake implementation.
4. Issue access JWT with server-generated `sub` (immutable user ID), issuer, audience, issued/expiry times, roles and session ID or credential version. Prefer asymmetric signing key, `kid` and key rotation; validate signature, algorithm, issuer, audience, time and active account/session policy. Use built-in resource server decoder; map authorities explicitly to ROLE_*; do not trust browser role. Proposed access lifetime 15 min, refresh 7 days (configurable). Immediate deactivation/revocation requires account/session checks or shared revocation state; otherwise document the remaining access-token lifetime. Never assume deleting refresh token instantly invalidates JWT.
5. Generate opaque random refresh/reset/verification tokens with cryptographic RNG; store hashes only. Refresh rotation in DB transaction locks current token, consumes once, creates successor; reuse revokes token family. Logout revokes refresh family and follows documented access-token revocation policy. Password change/reset revokes sessions and increments credential version. Reset and verify tokens expiring/single-use; generic forgot-password response; no reset token in logs; build link from trusted configured origin. Email jobs durable; local test adapter only.
6. Browser contract: access token in memory and sent as Authorization Bearer; refresh token in HttpOnly, Secure, appropriate SameSite cookie with restricted path. Prefer same-origin reverse proxy. Protect cookie-authenticated refresh/logout with CSRF token plus origin checks; define login CSRF policy too. If splitting filter chains, cookie paths retain CSRF and bearer-only paths may disable it only if no ambient credentials accepted. Exact CORS origin allowlist and credentials only when needed. Never allow wildcard origins with credentials. Do not store tokens in localStorage by default.
7. Configure `SecurityFilterChain`: public GET catalogue, category/brand/reviews and minimal health; explicit auth routes; role-specific admin/customer/staff routes; everything else deny. Enable method security. Use `@PreAuthorize` plus ownership in service/repository predicates. No blanket `/api/** permitAll`. Secure OpenAPI and Actuator outside local. HSTS at HTTPS edge, CSP on React host, no-sniff, frame restrictions, no-store for private data.
8. Add throttling, request limits, validation, safe error handlers, security events. Multi-instance rate limiting requires gateway/shared store; local Caffeine/Bucket4j state is not a distributed guarantee. Trust forwarded IP only from known proxy.

**Endpoints:** POST `/auth/register` (201), `/auth/login` (200), `/auth/refresh` (200), `/auth/logout` (204), `/auth/forgot-password` (202), `/auth/reset-password` (204), `/auth/verify-email` (204); all prefixed `/api/v1`. Add authenticated password change and MFA enrollment/challenge once policy chosen. Limit public routes precisely. Reset cannot elevate privileges.

**Tests/exit:** wrong credentials/disabled account, duplicate normalized email, expired/tampered/wrong-audience JWT, role escalation attempts, refresh reuse/concurrent rotation, reset expiry/reuse, token revocation, throttling, CSRF cookie path, CORS, no hash exposure, admin MFA policy. All 401/403 correct and logs redacted. Commit `feat: secure identity and authentication`.

## 9. Phase 04 — User and address management

**Technologies:** Spring Data JPA, Bean Validation, projections, `Page`, optimistic locking, audit. Create V4; user profile DTOs exclude roles/status/credential fields from customer edits. Derive user ID from principal, never from request body. Email change needs re-verification and session policy. Admin enable/disable and staff provisioning require role checks and audit; avoid disabling last active admin without recovery procedure. Address ownership via `findByIdAndUserId`; validate Sri Lanka country/district and contact fields, normalize whitespace, cap address count; default change transactional with partial unique index. Use soft deletion or independent order snapshots so edits cannot affect past orders.

**Endpoints:** GET/PATCH `/users/me`; POST `/users/me/change-password`; GET `/admin/users?page=0&size=20`; PATCH `/admin/users/{id}/status`; POST `/admin/staff`; GET/POST `/addresses`; GET/PATCH/DELETE `/addresses/{id}`; PUT `/addresses/{id}/default`. Customer uses only own address, admin listing is minimized. `Page<UserSummary>` only for admin list; bounded address list. Tests: cross-account access 404, mass assignment, duplicate default race, role escalation, disabled token policy, historical address unchanged. Exit: account and address contracts documented; audit entries for admin changes.

## 10. Phase 05 — Categories and brands

**Technologies:** JPA, unique constraints, Caffeine, `@Cacheable`, after-commit invalidation. V5; create taxonomy entities and read APIs. Normalize names, unique case-insensitive keys, deactivate rather than delete referenced rows. Prevent new products using inactive taxonomy; decide whether inactive category hides products and enforce consistently. Public lists return active summaries only. Cache only public lookups with bounded TTL and maximum size; invalidate after successful commit (do not evict before rollback; consider transaction-aware cache or post-commit handler). Avoid cache self-invocation proxy trap. No cached authorization or stock decisions.

**Endpoints:** GET `/categories`, `/brands`; POST/PATCH `/admin/categories[/{id}]`, `/admin/brands[/{id}]`; PATCH status for deactivate. Tests: unique names including concurrency, customer cannot create, cache refreshed after commit, rollback not visible, inactive taxonomy behavior. Exit: stable IDs available to product module via public contracts.

## 11. Phase 06 — Products, specifications, images, search

**Technologies:** V6, Spring Data JPA Specifications, DTO projections, MapStruct or manual mapping, PostgreSQL indexes, optional pg_trgm/FTS, object storage, Bean Validation. Implement Product entity, typed specification per D02, image metadata, positive LKR price and unique SKU, immutable SKU policy after sale (or explicit audited update). Fields include processor, RAM GB, storage GB/type, GPU, display size/resolution, OS, battery, manufacturer warranty duration. Use `@Version` for admin updates; return 409 if stale. Only new products allowed. Product detail must not leak internal storage credentials or inactive data.

**Implementation order:** migration → entities/repositories → taxonomy API validation → product service/DTO → public/admin controllers → search specification → storage adapter → tests. Integrate inventory initialization in phase 07 transaction; do not publish products without inventory. Build search from bounded typed filters (`q`, brandId, categoryId, minPrice/maxPrice, ramGb, storageGb, processor, page, size, sort). Validate price range, input lengths and supported sorts. Use bind parameters; escape LIKE `%`/`_` when literal matching intended. Popularity sort needs approved metric (e.g. delivered units) and indexed/precomputed value; never claim unspecified ranking. Add stable ID tie-breaker; no unbounded `findAll()` in APIs. Use projections for list, detail fetch plan for one product, no collection fetch join with pageable query. Fetch images for page IDs in a second query or primary-image projection. Do not query each image or inventory per product; use batch read API.

**Endpoints:** GET `/products`, `/products/{id}`, `/products/suggestions?q=...` (limited); POST `/admin/products`, PATCH `/admin/products/{id}`, PATCH `/admin/products/{id}/status`, POST `/admin/products/{id}/images`, DELETE `/admin/products/{id}/images/{imageId}`. Image upload admin only, validate signatures/dimensions/decoded size, allow JPEG/PNG/WebP after verification, re-encode, strip metadata, random keys, no executable/SVG, private staging and public CDN only for approved assets. Storage is not transactional with DB: stage upload, commit metadata, cleanup orphan on failure/retry. Do not fetch arbitrary URLs (SSRF); signed direct upload must verify object before publish.

**Optimization:** start with indexed filters, projections and page size 20 max 100; measure before adding extensions. `pg_trgm` GIN supports suitable LIKE/ILIKE similarity predicates, FTS uses indexed tsvector for token search; verify hosting extension availability. Avoid broad leading-wildcard scans at scale. Cache stable public detail metadata only, not price/availability used at checkout; include normalized filter/sort/page in any search cache key and limit cardinality. Use ETag conditional GET for public representations, not sensitive personalized data.

**Tests/exit:** 400 invalid range/sort/page/size, SKU collision, public only active, image invalid/malicious rejected, optimistic edit conflict, search filters combine properly, stable ordering, bounded SQL query count independent of page size, EXPLAIN baseline. No storage/provider secrets in response.

### Reusable pagination and DTO example

```java
// Illustrative Spring MVC fragment; ProductQueryService and ProductSummary are project classes.
@GetMapping("/products")
public PageResponse<ProductSummary> products(
        @RequestParam(defaultValue = "0") @Min(0) int page,
        @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
        @RequestParam(defaultValue = "newest") String sort) {
    Sort ordering = switch (sort) {
        case "newest" -> Sort.by(DESC, "createdAt", "id");
        case "priceAsc" -> Sort.by(ASC, "price", "id");
        case "priceDesc" -> Sort.by(DESC, "price", "id");
        default -> throw new InvalidFilterException("Unsupported sort");
    };
    return productQueryService.find(PageRequest.of(page, size, ordering));
}
```

Use static imports `Sort.Direction.ASC/DESC`, a consistent exception mapper and validation mechanism supported by chosen Boot version. Enforce page/offset upper bound and avoid integer overflow. The custom page DTO contains `items`, `page`, `size`, `totalElements`, `totalPages`, `hasNext`. `Slice` omits total counts; keyset cursor includes stable sort tuple, filter/owner scope and integrity validation. For audit descending tuple example:

```sql
SELECT id, action, occurred_at FROM audit_logs
WHERE (occurred_at, id) < (:last_time, :last_id)
ORDER BY occurred_at DESC, id DESC LIMIT :limit_plus_one;
```

Bind values; first page has no cursor predicate. Opaque signed cursor is not authorization; enforce role and ownership separately.

## 12. Phase 07 — Inventory management

**Technologies:** V7, PostgreSQL conditional UPDATE, row locking, transactions, unique constraints, `@Version`, audit. Define stock semantics explicitly: available = sellable unreserved stock, reserved = allocated not shipped; physical on-hand = available + reserved before shipment. On stock receipt available += qty; reserve available -= qty and reserved += qty; cancel reserved -= qty and available += qty; ship reserved -= qty; failed shipment does not restore until physical return verified; inspected sellable return increases available, defective return goes to separate non-sellable handling. Admin cannot directly overwrite reserved quantity. Add ledger entry for each movement with reference and actor. Product creation initializes zero stock in same transaction via InventoryModuleApi; inventory read API accepts batch IDs.

```sql
-- Atomic reservation; positive qty validated before invoking.
UPDATE inventory
SET quantity_available = quantity_available - :qty,
    quantity_reserved = quantity_reserved + :qty,
    version = version + 1, updated_at = now()
WHERE product_id = :product_id AND quantity_available >= :qty;
```

In Spring Data use `@Modifying` native query and check exactly one affected row, inside order transaction; zero => stock conflict. Do not mix stale managed entities with bulk updates; flush/clear appropriately or use separate JDBC implementation. Alternative pessimistic lock + check/update in same transaction; choose one primary algorithm. Lock/update multiple SKUs sorted by ID. Record reservation per order in phase 10; release/consume only once via conditional reservation state transition. Keep transactions short; no external calls while locked. Low-stock threshold configured; event after crossing threshold, not every read.

**Endpoints:** GET `/admin/inventory`, GET `/admin/inventory/{productId}`, POST `/admin/inventory/{productId}/adjustments` (reason and quantity), GET `/admin/inventory/{productId}/transactions` (cursor/slice). No public stock-write routes. Public availability summary through product. Tests: two concurrent orders for last item (real separate transactions), failed second SKU rolls back first, negative values blocked, duplicate release/ship no effect, ledger matches balances, concurrent admin adjustment. Exit: no overselling under concurrency; inventory and product integrations pass.

## 13. Phase 08 — Shopping cart

**Technologies:** V8, JPA projections, unique pair constraint, transactions, optimistic cart version. One cart/customer, find-or-create safely with unique constraint/upsert. Add/update positive quantity and configured maximum, validate active product and current availability; cart does not reserve stock. Lock cart or use version to prevent lost edits. Batch-fetch products/stock for summary, calculate subtotal using current server price; flag unavailable items; no trusting client price. Cart price may change before checkout. Keep cart and item counts bounded.

**Endpoints:** GET `/cart`, POST `/cart/items` (productId,quantity), PATCH `/cart/items/{id}` (quantity/version), DELETE `/cart/items/{id}`, DELETE `/cart`. All customer only; item ownership via cart user. Tests: duplicate item race, quantity zero/negative, inactive/out-of-stock, cross-account mutation, concurrent updates, price changes, no reservations from cart. Exit: cart read/write contract with stable DTO and no N+1 queries.

## 14. Phase 09 — Delivery fee calculation

**Technologies:** V9, BigDecimal, JPA, optional bounded zone cache. D04 must be approved. Admin manages configured zone, fee, active status, version; validate district from trusted address, not user-supplied fee. Missing/inactive zone rejects checkout. No invented Sri Lanka prices; local seed fixtures clearly labeled. Calculate authoritative quote; snapshot fee on order. Cache zone metadata only if final checkout reads current version/fee and invalidation is reliable. Admin audit changes.

**Endpoints:** GET `/delivery/zones` (public supported areas if approved), POST/PATCH `/admin/delivery/zones[/{id}]`; POST `/checkout/quote` becomes available with phase 10. Tests: unknown/inactive zone, price zero allowed for approved free delivery, negative rejected, stale quote conflict. Exit: fee rules documented and verified.

## 15. Phase 10 — Checkout, orders, COD and durable events

**Technologies:** V10–V13, `@Transactional`, atomic stock updates, idempotency keys, immutable snapshots, PostgreSQL unique constraints, BigDecimal, outbox. This is the critical path, not generic CRUD.

1. Define quote DTO: customer selects addressId; backend reads current cart, active products, current fee, calculates subtotal and total, returns quote version/hash and expiry; quote is not reservation. On confirmation recalculate and return 409 if materially changed; require new confirmation rather than silently increasing cost.
2. `POST /orders` requires `Idempotency-Key`, addressId and quote/cart version. Scope key by authenticated customer and operation; hash canonical request fields; same key/same request returns original result, same key/different request 409. Claim key via unique insert/upsert in transaction, handle simultaneous retries without leaving a failed transaction usable; response lost after commit must replay. Set retention policy; do not expire keys while clients can reasonably retry. Never let duplicate requests create two orders.
3. Lock customer cart/version and re-read ownership; validate address and product/fee snapshots; recheck active status under suitable row lock/version strategy. Create unique order number using sequence or random ID plus unique constraint (not `MAX+1`). Persist order and items, address and warranty snapshots. Reserve sorted SKU quantities, create reservation rows and inventory ledger. Create one COD payment PENDING matching total; clear only purchased cart state. Write order history, audit and outbox event in same transaction. Any failure rolls everything back. External email must not happen inside transaction.
4. Define order transitions explicitly: ORDER_PLACED → CONFIRMED → PROCESSING → PACKED → SHIPPED → OUT_FOR_DELIVERY → DELIVERED; OUT_FOR_DELIVERY → DELIVERY_FAILED → OUT_FOR_DELIVERY; pre-shipment states → CANCELLED; approved return outcome separate. No arbitrary status assignment. Use state transition methods and locks/version. Reject invalid transitions 409. Cancel pre-shipment only, release each reservation exactly once, update unpaid payment to approved terminal state, audit and notify. Expire only eligible unconfirmed orders through same cancellation path, using bounded scheduled batches and multi-instance claim/lock. Customer cancellation races shipment under same order lock; only one wins.
5. Payment `PENDING` is not money received. No customer payment-write API. Record exact collected amount and staff identity only at delivery completion (phase 11). Cash handover/reconciliation separate from collection. Failed retry remains PENDING per C. Terminal states D12 approved before enabling. Refund only against collected amount in phase 13.
6. Use durable outbox: event ID, versioned event type, minimal payload, stored in transaction; worker claims batch with `FOR UPDATE SKIP LOCKED` or lease, commits claim, calls provider outside lock, records success/retry with backoff and dead-letter visibility. At-least-once delivery means consumers dedupe event IDs; provider idempotency when available, acknowledge possible duplicate external messages. `@TransactionalEventListener(AFTER_COMMIT)` alone is not durable. Spring Modulith event publication registry is an alternative with verified persistence/replay semantics. Use bounded executor, not unbounded threads. Critical audit entries transactional.

### Checkout pseudocode (not drop-in implementation)

```java
@Transactional
public OrderReceipt placeOrder(CustomerId customer, CheckoutCommand command, String key) {
    // Claim first; same successful request returns original result before reading cleared cart.
    var claim = idempotency.claim(customer, "PLACE_ORDER", key, command);
    if (claim.isReplay()) return claim.receipt();
    var cart = carts.lockForCheckout(customer, command.cartVersion());
    var address = addresses.requireOwned(customer, command.addressId());
    var quote = pricing.recalculateAndValidate(cart, address, command.quoteToken());
    var order = orders.save(Order.create(customer, quote, address));
    inventory.reserveForOrder(order.id(), quote.sortedItems());
    payments.createPendingCod(order.id(), order.total());
    carts.clearPurchased(customer, cart.version());
    history.recordPlaced(order);
    audit.recordPlaced(customer, order.id());
    outbox.append(OrderPlacedEvent.from(order));
    return idempotency.complete(claim, order.receipt());
}
```

The pseudo contracts must be implemented; transaction annotations require proxy invocation and proper propagation. Do not swallow exceptions; unchecked business exceptions trigger rollback by default; configure checked exception rollback if needed. Retry only transient deadlocks/serialization failures outside failed transaction, bounded and idempotent. Use lock ordering order→delivery/payment→inventory consistently, cart locked first only on checkout where existing order lock is not needed. Validate against actual query plans and contention.

**Endpoints:** POST `/checkout/quote`, POST `/orders`, GET `/orders` (customer Page), GET `/orders/{id}`, POST `/orders/{id}/cancel`, GET `/admin/orders`, PATCH `/admin/orders/{id}/status` (allowed admin transitions only), GET `/orders/{id}/payment` (own summary), GET `/admin/payments`, POST `/admin/payments/{id}/reconcile` after D06. All `/api/v1`. Tests: duplicate key concurrent and replay, mismatched payload, invalid address, stale quote, manipulated totals, last-item race, rollback after payment/outbox failure, snapshot immutability, order cancellation vs shipment, invalid transition, pending COD, unauthorized access. Exit: atomic checkout and cancellation verified with real PostgreSQL. Keep shipment disabled until phase 11.

## 16. Phase 11 — Delivery management and COD completion

**Technologies:** V14, state machine methods, JPA projections, pagination, transactions, audit, outbox. `FulfillmentService` coordinates order, delivery, payment and inventory public contracts. Staff account must be active and have DELIVERY_STAFF role. Admin assigns/reassigns before delivery, with reason and history; staff only sees own assignment and minimum contact data. Assignment may occur while packed, but shipment must consume reservation in same transaction as status update. No automatic restock for failed delivery. Maintain separate delivery states PENDING_ASSIGNMENT, ASSIGNED, IN_TRANSIT, DELIVERY_FAILED, DELIVERED (add cancelled/terminal return states only after D05). Do not infer payment success from delivery status.

Completion locks order, then delivery and payment; verifies assigned staff, current OUT_FOR_DELIVERY/IN_TRANSIT, amount exactly equals pending COD amount, records collector and time, marks payment COLLECTED and delivery/order DELIVERED together, appends history/audit/outbox. Duplicate completion must be safe (return same receipt or 409 for mismatched request). Reconciliation records actual handover to store, not another collection. Failure records reason and attempt, keeps payment PENDING for retry, permits approved retry/reassignment only. Terminal failure requires approved physical return and inventory policy; do not restock merely on failed attempt. Never accept raw arbitrary status transitions.

**Endpoints:** GET `/deliveries/assigned` (staff Page/Slice), GET `/deliveries/{id}` (assigned staff/admin), POST `/admin/orders/{id}/delivery-assignment`, POST `/admin/orders/{id}/ship`, POST `/deliveries/{id}/start`, POST `/deliveries/{id}/complete` (cashReceived, idempotency key), POST `/deliveries/{id}/fail` (reason), POST `/admin/deliveries/{id}/retry`, GET `/orders/{id}/tracking` (owner). Admin may view assignments and manage workflow but collection restricted to authorized assigned staff per B role matrix. Tests: wrong staff, wrong amount, duplicate completion, invalid transition, cancellation/shipment race, failure/retry, reassignment, rollback if payment/history write fails, no paid status on failure. Exit: end-to-end COD delivery and stock conservation pass.

## 17. Phase 12 — Reviews and notifications

**Reviews:** V15, D09, JPA projection, `Slice`, indexed aggregates, validation. Verify delivered purchase via OrderModuleApi, one review per product/customer if approved, rating integer 1–5, comment length and plain text. Admin moderates with audited reason; public endpoint shows approved reviews only. Calculate average/count using SQL aggregate, not loading all reviews; invalidate public aggregate cache after commit. Store order item reference for verification. Customer cannot assign moderation status. Return policy may affect eligibility; approve before enforcement.

**Endpoints:** GET `/products/{id}/reviews`, POST `/products/{id}/reviews`, PATCH/DELETE `/reviews/{id}` (own), PATCH `/admin/reviews/{id}/moderation`. Tests: undelivered customer denied, duplicate review, invalid rating, XSS payload treated as text, moderation visibility, aggregate correctness.

**Notifications:** V16; durable outbox worker, Spring Mail/provider adapter, scheduled retries, bounded executor, dedupe. Subscribe to order placed/status changed, delivery events, low-stock event and account mail commands; persist in-app notification and delivery attempt with unique event/recipient/channel. Resolve authorized recipient, minimize PII payload, do not email other customers. Retry transient errors with exponential backoff+jitter; permanent failure visible to operations. Timeouts for provider, no network in order transaction. Reuse auth email worker or common durable delivery contract; do not build two independent queues. If auth mail is needed before phase 10, introduce minimal outbox migration earlier and reuse it (renumber only before any migration is applied). No SMS without provider/consent approval.

**Endpoints:** GET `/notifications` (Slice/cursor), GET `/notifications/unread-count`, PATCH `/notifications/{id}/read`, POST `/notifications/read-all` (bounded bulk update). Owner only. Tests: event dedupe, crash after commit, provider failure does not roll back order, retry, unauthorized read, unread count; verify concurrent workers cannot claim same active lease. Exit: durable notification delivery demonstrated with fake provider; actual provider verified in staging before launch.

## 18. Phase 13 — Warranty, returns and refunds

**Technologies:** V17–V18, transactions, lock ordering, immutable snapshots, history, audit, idempotency. D07/D08 and legal/business policies must be approved. Warranty uses order-item manufacturer terms at purchase; approved start date, expiration and evidence. Record claim status and actor/time, no invented manufacturer policy. Owner opens claim for eligible item, admin reviews and records resolution. Do not equate warranty claim with refund or cancellation.

Return request references delivered order/item, quantity, reason, request time. Enforce approved seven-day cutoff using trusted server time, not browser clock; validate quantity against previous pending/approved/processed returns with order/item locks. Suggested workflow REQUESTED → APPROVED/REJECTED → RECEIVED → INSPECTED → RESOLVED, with history; final statuses to approve. Record physical receipt and inspection before adding sellable inventory. Refund ledger records approved amount, method/reference and actual processed confirmation; not every return requires refund. Lock payment and sum prior pending/processed refund allocations; never exceed collected amount; duplicate requests safe. No online gateway; cash/manual process is subject to approved policy, not an automatic API transfer. Full refund may set payment REFUNDED; partial remains COLLECTED with ledger balance. Keep original sale and invoice immutable; use approved credit document policy. Do not set entire order RETURNED for partial return unless explicitly designed.

**Endpoints:** GET `/warranties`, POST `/warranties/{id}/claims`, GET `/warranty-claims/{id}`, PATCH `/admin/warranty-claims/{id}/status`; POST `/orders/{id}/returns`, GET `/returns`, GET `/returns/{id}`, POST `/admin/returns/{id}/approve`, `/reject`, `/receive`, `/inspect`, `/resolve`; POST `/admin/returns/{id}/refunds`, POST `/admin/refunds/{id}/confirm`. All customer reads owner-scoped; admin writes audited. Tests: cutoff exact boundary, wrong owner, quantity over-return, concurrent duplicate refund, unpaid order refund denied, damaged stock not sellable, warranty snapshot survives product changes. Exit: policy-approved flows, money and stock reconciliation tests. Do not enable unresolved policies in production.

## 19. Phase 14 — Invoice generation

**Technologies:** V19, PDF library, durable background job, private object storage, idempotency. Define issue event (delivery/payment confirmation for receipt; order confirmation is not proof of payment), tax fields, numbering and credit-note policy with business owner. Generate from immutable snapshots; use `BigDecimal`, currency LKR, UTC timestamps formatted for Sri Lanka. Unique invoice number from DB sequence, unique order/document type or version according to policy. PDF generation outside order transaction; worker retries safely, private storage key, checksum/version, no public permanent URL. Download via authenticated API or short-lived signed URL after owner/admin authorization. Preserve original document; regenerate only if policy permits and audit.

**Endpoints:** GET `/orders/{id}/invoice`, GET `/invoices/{id}/download`, GET `/admin/invoices`, POST `/admin/invoices/{id}/retry` (failed jobs only). Tests: unauthorized PDF access, duplicate event, correct totals and snapshots, generation failure retry, no paid receipt for PENDING, storage cleanup. Exit: invoice readable, matches order and payment, access protected. PDF library license reviewed.

## 20. Phase 15 — Dashboard, reports and audit

**Technologies:** SQL aggregate queries, DTO projections, `Page`/keyset, indexes, read-only transactions, Caffeine for non-sensitive aggregate cache if needed, async exports. Reporting consumes public read contracts or explicitly approved read-only SQL views; no direct write access to other modules. Define sales metrics: placed order value differs from collected COD; refunds reduce net collected revenue; cash reconciliation differs from collection. Report date range in Asia/Colombo converted to UTC half-open interval [start,end). Limit range and export size; stream large export outside long-lived HTTP transactions, use background jobs for large data. Avoid spreadsheet formula injection in CSV (escape dangerous leading characters). Never cache personalized reports under shared keys. Materialized views only after measured need, expose refresh time.

**Endpoints:** GET `/admin/dashboard`, `/admin/reports/sales`, `/orders`, `/inventory`, `/deliveries` under `/admin/reports`; POST `/admin/reports/exports`, GET `/admin/reports/exports/{id}` and download; GET `/admin/audit-logs` cursor, filters allowlisted. Audit module exists from phase 03, not added at end: record who/what/when/resource/result/reason/request ID for admin changes, order transitions, collection/refunds, security-sensitive account actions; append-only, no password/token/address dumps, restricted retention and read access. Critical business audit writes same transaction; failed auth audit recorded safely independent of failed business transaction. Logs are not a substitute for audit history.

**Tests/exit:** fixtures for placed vs delivered vs collected vs refunded vs reconciled totals, date boundaries, no unauthorized reports, bounded query time, audit append-only and redacted, cursor stable, export ownership. Reconcile reports with ledger independently. Document definitions and measured query plans.

## 21. Optimization standards — apply in every phase

| Technique | Apply to | Implementation and verification |
|---|---|---|
| Offset pagination / Page | product/admin users/orders | 20 default, 100 max, stable sort and bounded offset; count query measured |
| Slice | reviews/notifications/tracking | fetch size+1, no total count; stable order |
| Keyset / cursor | audit, inventory transactions, long histories | composite index and stable tuple; signed cursor, filter binding |
| Sorting and filtering | catalogue/admin lists | allowlist, typed params, parameter binding, deterministic ID tie-break |
| DTO projections | public list/read/report | select only needed fields, no entity JSON serialization |
| Lazy loading | JPA relations | explicit lazy on to-one where supported; map inside transaction; OSIV false |
| N+1 prevention | catalogue/cart/orders | projection, batch queries or entity graph; query-count integration test |
| Fetch joins/entity graphs | single aggregate detail | fetch required relations only; avoid collection fetch join with pagination |
| BatchSize/JDBC batch | measured bulk reads/writes | choose batch size, flush/clear chunks; identity IDs may disable insert batching |
| Read-only transactions | query services | hint not security guarantee; avoid accidental writes; map before exit |
| Dirty checking | entity updates | managed entity methods; avoid redundant save; beware bulk update stale context |
| HikariCP | all DB access | bounded pool, monitor pending/acquisition, DB budget per replica |
| Indexes and EXPLAIN | search/ownership/history | matching predicates/order, measure before/after, no redundant index |
| FTS/pg_trgm/GIN | product search | indexed expressions matching query; compare latency and relevance |
| Caffeine | public stable category/brand lookups | bounded cache, TTL, after-commit eviction; hit/miss metrics |
| @CachePut | optional cache updates | only committed stable values; prefer eviction when simpler |
| ETag / compression | public catalogue JSON | conditional GET, compression threshold; no private shared cache, avoid secret compression side channels |
| Idempotency | orders, completion, refund | unique scoped key, request hash, transactional result, concurrency test |
| Atomic SQL / pessimistic locks | stock/order fulfillment | conditional update or lock, consistent order, short transactions |
| Optimistic locking | product/address/cart/admin edits | @Version, stale writes 409; not a substitute for stock allocation algorithm |
| Batch/bulk update | cleanup, unread marks | bounded jobs, transactional updates, persistence context management |
| Timeouts and limits | API/DB/provider | request/body/query/connection timeout, page and export caps; reject safely |
| Async / CompletableFuture | provider calls, exports | bounded executor and explicit context; not core consistency |
| Scheduled processing | expiry/outbox/cleanup | claim/lease or leader lock, idempotent jobs, metrics |
| Virtual threads | optional blocking I/O optimization | benchmark supported Boot/JDK configuration; DB pools still bound concurrency |
| Object storage/CDN | laptop images | thumbnails, compressed WebP/AVIF where supported, verified metadata; private PDF |
| Resilience | external provider | timeout, bounded retry with jitter, circuit breaker if needed; no blind retry of writes |
| Logging/metrics | all phases | structured redaction, correlation ID, latency percentiles, pool/queue metrics |

### What not to optimize prematurely

Do not add Redis, Kafka, RabbitMQ, Elasticsearch, Kubernetes, read replicas, partitioning, Spring Batch or native images solely for résumé value. Trigger Redis/shared cache or distributed rate limiter when multiple replicas require shared state; search engine only after PostgreSQL relevance/latency inadequate; external broker only when independent consumers or throughput justify operational overhead; replicas only for measured read load and with explicit consistency semantics; partitioning only for large tables/retention; Kubernetes only for deployment complexity requiring it. Benchmark virtual threads and GraalVM startup/memory versus ordinary JVM before adopting. Spring Modulith is optional, not a requirement for modular monolith.

## 22. Security threat and prevention matrix

| Threat | Control | Required negative test |
|---|---|---|
| SQL injection | bound queries, no dynamic SQL concatenation, sort allowlist | special characters treated as data |
| XSS | plain text or sanitized approved HTML, React escaping, CSP | review/name script rendered inert |
| CSRF | protect cookie paths, origin/CSRF token policy | missing/wrong token rejected |
| IDOR/BOLA | owner-scoped queries and method authorization | customer A cannot access B's order/address/cart/PDF |
| Broken function authorization | deny by default, role and staff assignment | CUSTOMER cannot call admin or delivery write |
| Mass assignment | explicit request DTO fields | injected role/status/price ignored or rejected safely |
| Brute force/credential stuffing | bounded account/IP throttling, MFA, password checks | threshold and recovery verified |
| JWT theft/replay | HTTPS, expiry, signing validation, session revocation/rotation | expired/tampered/wrong audience/reused refresh denied |
| Session fixation | rotate credentials on authentication, secure cookies | old session unusable under policy |
| SSRF | no arbitrary outbound URLs, allowlisted provider endpoints, block internal redirects | unapproved URL not requested |
| File traversal/malware | generated keys, signature/decode/dimension limits, scanning | path traversal, oversized or unsupported image rejected |
| DoS/resource exhaustion | gateway limits, body/query/timeout/pagination caps, bounded pools | huge size/filter rejected, overload handled |
| DDoS | CDN/WAF/edge rate controls | staging configuration review; no unauthorized external load tests |
| Clickjacking/MIME sniffing | frame-ancestors, nosniff, appropriate content type | header assertion |
| Sensitive data leakage | response allowlists, private no-store, TLS, log redaction | no hash/token/PII in errors/logs |
| Dependency/supply chain | locked reviewed versions, SBOM, scans, pinned CI actions | CI blocks unacceptable vulnerabilities/secrets |
| Misconfiguration | separate profiles, private DB/management, least privilege | production cannot start with insecure defaults |
| Price/fee manipulation | backend current price and quote verification | forged totals cannot change amount |
| Overselling/races | atomic reservations/locks and constraints | concurrent last-item test |
| Duplicate order/refund | scoped idempotency/unique constraints | concurrent replay yields single record |
| Fake COD | staff assignment, exact cash amount, atomic completion | wrong staff/amount denied |
| Fake review | delivered purchase verification | nonbuyer rejected |
| Status manipulation | allowed transitions and audit | direct delivered/cancel after shipment rejected |
| Log injection | structured logs, sanitization, no raw secrets | newlines cannot forge log entry |
| Open redirect | configured trusted origins | arbitrary redirect rejected |

Follow OWASP ASVS and OWASP API Security Top 10 as verification references, not as claims of certification. Implement authorization and validation in every module. Use data minimization, backup encryption, TLS, private storage, retention/deletion policies, least privilege for database users and application processes. Separate runtime DB account (DML) from migration account (DDL) in production; restrict audit mutation. Never use production data in local tests without approved anonymization. Treat email/reset links as sensitive; no token logging. Use HTTPS at edge, forwarded headers from trusted proxy only. Password hashing cost must be tuned under expected login traffic without weakening security. Perform manual threat-model review for each new endpoint.

## 23. Phase 16 — Testing, architecture validation, frontend integration and deployment

### Testing pyramid and execution

| Test layer | Tool | Scope |
|---|---|---|
| Unit | JUnit/Mockito | state transitions, pricing, validation, mapping, policy |
| Web slice | MockMvc + Security Test | HTTP contracts, roles, errors, validation, CSRF |
| Repository | DataJpaTest + PostgreSQL Testcontainers | constraints, query results, indexes/query counts |
| Integration | SpringBootTest + Testcontainers | full migrations, cross-module transactions, authentication |
| Concurrency | separate threads/transactions with barriers | last stock, duplicate checkout, cancel/ship, token rotation, refund |
| Architecture | ArchUnit or Modulith verification | dependencies, no cycles/internal access, layer rules |
| API smoke | Postman collection / Newman if selected | real end-to-end HTTP flows |
| Performance | k6/JMeter | normal and peak workload in authorized staging |
| Security | ZAP + manual negative cases | authenticated and guest routes, business abuse |
| Quality | JaCoCo, Checkstyle, SpotBugs, optional SonarQube | coverage and static checks; critical path coverage mandatory |

Use Testcontainers PostgreSQL matching production major version and disposable credentials; `@ServiceConnection` where supported or dynamic properties. Do not reuse local/Supabase/production DB. Force test datasource to container; fail if a non-test datasource is configured. If base config has mandatory DB env placeholders, override in test with container properties, not production fallback. For `@DataJpaTest`, ensure no embedded DB replacement. Run migration tests against previous schema/data as well as empty schema. Concurrency tests need independent real transactions and committed fixture data; do not wrap parent test in an uncommitted transaction. Verify query counts using test-only Hibernate stats or datasource instrumentation. External email/storage use deterministic fakes; staging smoke tests use real approved providers. Do not claim passing tests without actual output.

```powershell
.\mvnw.cmd clean verify
.\mvnw.cmd -Dtest=OrderServiceTest test
# if Maven Failsafe is configured for integration tests:
.\mvnw.cmd -Dit.test=CheckoutConcurrencyIT verify
```

### Essential end-to-end acceptance scenario

1. Admin logs in, creates category/brand/product/specifications/image, receives stock 2, configures test delivery zone.
2. Guest browses and filters active catalogue; protected endpoints return 401.
3. Customer registers/verifies/logs in, creates own address, adds laptop, obtains quote and places order with unique idempotency key; repeat same request returns same order.
4. Assert price snapshot, fee, payment PENDING, available 1/reserved 1, cart cleared, audit/event present.
5. Other customer cannot view order; customer cannot mark delivered. Admin confirms, processes, packs, assigns and ships; reservation consumed.
6. Assigned staff starts delivery, records failure (payment remains PENDING), admin retries; assigned staff completes with exact cash, payment COLLECTED, order DELIVERED.
7. Verify customer tracking, notifications, eligible review, invoice, collected report, admin reconciliation. Separately test pre-shipment cancellation restores stock and post-shipment cancel fails.
8. After policies approved, request eligible return, inspect, record refund; verify ledger, no excess refund, appropriate stock movement and report adjustment. Verify warranty claim flow.
9. Simulate provider outage and worker restart; order remains committed, jobs retry; restore database backup into separate environment and reconcile counts/totals.

### Performance plan

Proposed test baseline (not measured or approved): 5,000 products, 10,000 customers, 50,000 orders, 100,000 audit entries; normal workload 50 concurrent virtual users over 15 minutes, mix 70% browse/search, 15% cart, 10% order reads, 5% checkout/write; adjust to actual expected demand. Use synthetic data and reset isolated DB. Record p50/p95/p99, throughput, error rate, CPU, heap/GC, Hikari pending, DB locks, slow queries, outbox lag. Propose p95 <2 s for common APIs under agreed load, p95 <500 ms catalogue target and <1% unexpected errors; business 409/429 measured separately. Test peak, soak and recovery. Baseline before optimization; change one variable, repeat same dataset/workload; retain reports in docs. Never call these settings optimal without results. Do not run attack/load tooling against third-party/production systems without explicit authorization.

### Frontend integration (SDLC phase 5 boundary)

Backend exposes reviewed OpenAPI, stable DTOs/status codes, zero-based pagination, LKR amounts (decimal strings recommended for exact money transport), ISO-8601 UTC timestamps, auth cookie/CSRF contract, CORS and idempotency semantics. React customer/admin/staff screens use documented endpoints; UI role checks are convenience only. Frontend never calculates authoritative price, status, permission or stock. Document token renewal behavior, quote conflicts and safe retry. Generate Postman collection with environment variable `baseUrl`, customer/admin/staff tokens and synthetic test IDs; do not commit real tokens. React implementation itself is outside this backend guide.

### CI/CD and quality gates

On every PR: clean checkout, setup Java 21, verify Maven Wrapper, run `./mvnw -B clean verify`, PostgreSQL integration tests, architecture tests, coverage/format/static checks, dependency and secret scans; upload reports. GitHub branch protection requires checks/review; no direct main changes. Use least-privilege workflow permissions, pinned trusted actions and protected deployment environments; do not expose production secrets to untrusted PRs. Dependabot/CodeQL where available, OWASP Dependency-Check or equivalent, Gitleaks, Trivy image scan, SBOM; review false positives and time-bound exceptions. Build artifact once, tag with commit SHA, promote same image to staging then production. Do not silently skip failed tests. Suggested commits `feat(module): ...`, `test(module): ...`, `fix(module): ...`, `docs: ...`.

```yaml
# Illustrative workflow skeleton; choose and pin reviewed action versions/SHAs before use.
name: Backend CI
on:
  pull_request:
  push:
    branches: [main]
permissions:
  contents: read
jobs:
  verify:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: '21'
          cache: maven
      - run: chmod +x mvnw
      - run: ./mvnw -B clean verify
```

Add actual scanning/coverage jobs and artifact uploads; this skeleton does not implement them. Confirm chosen action versions against maintained releases. GitHub-hosted Linux runner must support Docker for Testcontainers. Protect production environment with approval and no auto-deploy from arbitrary branches.

### Production deployment (SDLC phase 7)

1. Choose hosting provider, managed/private PostgreSQL, TLS domain, object storage, SMTP/email service, secrets manager, region and budget. No provider assumed by source C.
2. Build JAR and multi-stage container with supported Java 21 runtime, non-root user, minimal image, pinned base digest, no build-time secrets, read-only filesystem where feasible, explicit writable temp area. Scan image. Set resource limits and JVM container memory policy; measure actual usage.
3. Configure `prod` profile with external secrets, validated required properties, `ddl-auto=validate`, no debug/SQL logs, no public Swagger or metrics. Separate Flyway migration job with DDL role from runtime app DML role; when migration job is authoritative disable runtime Flyway and validate schema. Run migrations once before compatible app rollout. For multi-replica rollout use expand/backfill/contract strategy, never destructive same-release schema change. Backup before migration.
4. Deploy private DB, restricted app network, HTTPS edge/reverse proxy, CORS exact origin, WAF, rate limits and request bounds. Public health endpoint minimal. Liveness checks JVM/process only; readiness includes DB and essential dependencies; nonessential email outage must not make checkout unavailable. Graceful shutdown stops new requests and completes bounded in-flight work; stop worker claims and allow lease recovery.
5. Staging migration, smoke, security and performance gates; verify role matrix, end-to-end COD, provider failure and backup restoration. Promote immutable artifact. Rollback app only if schema backward compatible; otherwise tested forward repair/recovery. Never blindly restore production DB after release (may lose orders); recovery requires incident owner and approved RPO/RTO.
6. Configure Actuator/Micrometer, private Prometheus scrape, Grafana dashboards, structured SLF4J/Logback logs with correlation ID, alert thresholds for p95 latency, 5xx, DB pool/locks, disk, failed logins, outbox age, failed payments/refunds and backup failure. No user IDs as unbounded metric labels. OpenTelemetry optional when tracing needed. Configure log rotation/retention and redaction.
7. Automated encrypted backups, point-in-time recovery if supported, separate storage/credentials, restore drill and documented RPO/RTO (business approval). Incident runbooks: revoke sessions/rotate keys, disable compromised account, contain provider failure, handle stock/payment discrepancy, communicate and preserve safe audit trail. Schedule dependency patching and periodic authorization review.

**Exit:** all required CI checks green; no unresolved critical security issue; approved policy decisions; passing acceptance and concurrency tests; measured load targets; tested rollback/restore; monitored HTTPS staging/production; runbooks and operational ownership. Do not claim 99.5% availability until measured over agreed period.

## 24. Requirement traceability and final completion checklist

| SRS range | Implementation phases | Evidence |
|---|---|---|
| FR-001–008 users | 03–04 | auth/profile/admin tests |
| FR-009–016 laptops | 06–07 | catalogue/image/availability tests |
| FR-017–020 category/brand | 05 | taxonomy tests |
| FR-021–028 search | 06 | filters/sort/pagination/query-count |
| FR-029–034 cart | 08 | quantity/ownership tests |
| FR-035–043 checkout/orders | 09–10 | quote, snapshots, idempotency, cancel |
| FR-044–049 COD | 10–11 | pending/collection/failure/reconciliation |
| FR-050–056 delivery | 09,11 | fee/assignment/tracking/completion |
| FR-057–062 inventory | 07,10–11 | stock ledger/concurrency/alerts |
| FR-063–066 reviews | 12 | eligibility/moderation |
| FR-067–070 notifications | 12 (auth mail earlier) | durable events/retry |
| FR-071–076 admin reports | 04,15 | report reconciliation/access |
| NFR-001–015 | all phases | performance, security, integrity, backup, audit and deployment gates |
| BR-001–018 | 00,03–15 | scope and negative business-rule tests |
| Additional warranty/returns/invoice | 13–14 | approved policy and verified tests |

### Repeat for every module / pull request

- [ ] Read relevant requirements and ADRs; update API/ERD if needed.
- [ ] Write migration with constraints and indexes; test clean/upgrade.
- [ ] Implement entity and repository with controlled fetch plan.
- [ ] Implement service with explicit transaction/invariants/ownership.
- [ ] Publish narrow module API and DTOs only when needed.
- [ ] Add controller, validation, safe errors, role checks, OpenAPI.
- [ ] Apply bounded pagination/filtering, query-count check and appropriate indexes.
- [ ] Add audit/event handling, avoid external calls inside transaction.
- [ ] Unit, repository, HTTP, security, integration and relevant concurrency tests.
- [ ] Run Maven verify, Postman smoke, review changes, commit and PR.
- [ ] Update docs and mark complete only with evidence.

### Release checklist

- [ ] All required decisions approved and source docs aligned.
- [ ] All 18 modules implemented or explicitly deferred with stakeholder approval.
- [ ] All required API endpoints, DTOs, status transitions, error contracts documented.
- [ ] All FR/NFR acceptance tests mapped; security and performance evidence retained.
- [ ] Database migration, backup/restore, concurrency, reconciliation verified.
- [ ] No exposed secrets, private data, public admin access or unbounded endpoints.
- [ ] CI scans and architecture tests pass; deploy immutable artifact.
- [ ] Monitoring, alerts, rollback and incident response rehearsed.

## 25. Official implementation references (consult version-specific docs)

These are reference entry points, not claims that a particular release was verified during preparation.

- Spring Initializr: https://start.spring.io/
- Spring Boot: https://docs.spring.io/spring-boot/
- Spring Security: https://docs.spring.io/spring-security/reference/
- Spring Data JPA: https://docs.spring.io/spring-data/jpa/reference/
- Spring Modulith: https://docs.spring.io/spring-modulith/reference/
- PostgreSQL: https://www.postgresql.org/docs/
- Flyway: https://documentation.red-gate.com/flyway
- Testcontainers: https://java.testcontainers.org/
- OWASP API Security: https://owasp.org/www-project-api-security/
- OWASP Cheat Sheet Series: https://cheatsheetseries.owasp.org/
- OWASP ASVS: https://owasp.org/www-project-application-security-verification-standard/
- Maven: https://maven.apache.org/guides/
- GitHub Actions: https://docs.github.com/actions
- k6: https://grafana.com/docs/k6/

## 26. Instruction for coding assistants / developers

Use this guide as the proposed engineering contract. Start at phase 00 and implement only the next approved vertical slice. Before modifying files, inspect existing repo, branch, migrations, dependency versions and test configuration. Do not invent business decisions or silently change architecture. Never run destructive SQL or access production services. For each task output changed files, rationale, migration/API impact, tests actually executed and exact results, security/performance implications and known limitations. If tests fail, fix or document blocker; do not claim completion. Do not generate the entire backend in one uncontrolled change. Keep source B folder structure as reference, apply documented refinements, and preserve module boundaries.

**Immediate next action:** approve identity/role and specification design decisions, initialize the repository and local isolated database, establish health/CI, then implement identity and authentication with tests. The rest of this document is the ordered roadmap, not a claim of working code.
