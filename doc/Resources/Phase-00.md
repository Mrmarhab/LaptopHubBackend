LaptopHub — Phase 00: Final Design and Phase 01 Handover
Version 1.0 | 9 December 2026 | Status: design baseline prepared under delegated decision authority; owner review at Phase 01.

This is the controlling Phase 00 design document. It completes the design checklist, not the implementation. The owner will manually create files, run commands and test each future phase, using AI for code and explanations. No further design approval questionnaire is required now. Review this document before implementing Phase 01; do not interpret it as evidence of a running backend.
1. Step 01 — Scope (owner approved)
Single-vendor Sri Lankan store, new laptops only, LKR, district-based islandwide delivery, Cash on Delivery (COD) only. Guest browsing, search and comparison; authenticated customer cart and checkout. Includes all 18 backend modules below, warranty, partial returns, manual bank-transfer refunds, invoices and receipts. No coupons, online checkout payment, multivendor, used products, international shipping, AI recommendations, mobile apps or microservices.
2. Step 02 — Business rules (owner approved)
BUSINESS_RULES.md v1.0 contains BR-001–106 and is retained unchanged. Key binding decisions:
- One role per account; customer email and SMS OTP verification before checkout. OTP six digits, five minutes, five attempts, 60-second resend cooldown. Email link 24 hours, reset link 15 minutes, single use.
- Cart does not reserve inventory. Order placement reserves; unconfirmed orders expire after 24 hours. Confirmed orders retain reservation until cancellation or shipment. Shipment consumes stock once. Available = physical on-hand minus reserved. Alert when available crosses to 3 or below; deduplicate until stock recovers.
- Five units per product and twenty distinct products per order. Customer confirms changed price; server calculates all totals and snapshots address, price, SKU, name and warranty. Product IDs BIGINT. Typed 1:1 specifications.
- Cancel before shipment only. Three failed delivery attempts then return to store and inspect. Track individual serials before shipment. No automatic restock after failed delivery or damaged return.
- COD pending at placement, collected only by assigned staff on successful handover; administrator separately reconciles collected cash. Invoice at shipment, paid receipt after collection.
- Seven-day eligible defective/damaged/incorrect-item return window, partial returns permitted, subject to applicable rights. Manual bank transfer with verified reference; eligible full seller-fault returns include original delivery fee once. Store coordinates manufacturer warranty claims.
- Business notifications in-app only; verification, activation and recovery email plus authentication SMS are separate. Admin configures real district charges later; displayed price includes applicable tax. Admin MFA before public release.
3. Step 03 — Roles and permissions (delegated decisions)
Three fixed stored roles: CUSTOMER, ADMIN, DELIVERY_STAFF. GUEST is anonymous. users.role_id NOT NULL references roles.id; no join table. Public registration always CUSTOMER, ignores/rejects role input. Initial administrator via one-time offline provisioning command using secret input (no default credentials, no public bootstrap endpoint); additional admins only by audited manual provisioning. No role-change API. Disable accounts rather than hard-delete; separate restricted privacy/anonymization process. Staff invitation via expiring single-use activation link (24h). No admin override to falsely complete delivery or collect COD. TOTP for admins mandatory at public release; recovery codes hashed, single use. Disabled accounts and changed credentials immediately invalidate protected access and refresh sessions through current account lookup and credential version check.
Operation	Guest	Customer	Admin	Staff
Register	yes	—	—	—
Login, recovery, verification initiation	public with rate limits	yes	yes	yes
Own profile, password, logout	—	own	own	own
Browse, search, compare, visible reviews and availability	yes	yes	yes	—
Product, image, brand, category CRUD/deactivation	—	—	yes	—
Exact stock, adjustments, serials, movement history	—	—	yes	—
Addresses, cart, quote, checkout	—	own	—	—
Order history, detail, eligible cancellation, tracking	—	own	all; admin actions only	assigned delivery view only
Confirm, process, pack, ship, pre-shipment reject	—	—	yes	—
District fees and staff assignment	—	—	yes	—
Delivery progress, failed attempt, cash collection + completion	—	—	read only	assigned only
Cash handover reconciliation	—	—	confirm	submit own collection handover
Customer/staff account activation or deactivation	—	—	yes	—
Reviews	read	eligible own create/update	moderate, never alter rating	—
Notifications	—	own	own	own
Warranty and returns	—	own request/read	manage, inspect, approve	—
Refund	—	own status only	approve/record verified transfer	—
Invoice and receipt	—	own download	read all	—
Reports and audit	—	—	read	—
Modify audit history	—	—	—	—


Enforce default deny, HTTP method and endpoint rules, method-level @PreAuthorize, service-layer owner/assignment checks and current account status. Derive actor ID from authenticated principal, never request body. Public catalogue uses separate sanitized projections. Cross-account resource lookup returns 404; wrong role 403; missing/invalid credentials 401. Public authentication endpoints are accessible without a token but enforce eligibility and throttling. Audit privileged actions in the same transaction. Admin cannot deactivate the last active admin via normal API.
4. Step 04 — Technology stack
Technology	Adopt when	Usage
Java 21 LTS, Maven Wrapper, IntelliJ, Git/GitHub	01	language, reproducible builds, manual development
Spring Boot maintained stable release, Spring MVC, Jackson	01	REST JSON, single executable JAR
PostgreSQL 17 supported patch release, JDBC, JPA/Hibernate, HikariCP	01	persistence and pooling
Flyway + PostgreSQL database support	01	immutable versioned migrations
Actuator, Micrometer	01	health, metrics
Jakarta Validation, ProblemDetail, SpringDoc OpenAPI	02	validated DTOs, errors, documentation
ArchUnit	02	module boundaries; no Spring Modulith dependency initially
Spring Security, OAuth2 Resource Server/JOSE, Argon2id, Bucket4j	03	JWT validation, hashing and throttling
Spring Mail/provider adapters, SMS adapter	03	verification/recovery; fake adapters in tests
Spring Cache + Caffeine	05	bounded local public lookup caches
JPA Specifications, DTO projections, PostgreSQL indexes	06	catalogue filtering, pagination
S3-compatible object storage, image decoder/re-encoder	06	public product media; private documents
Atomic SQL, transaction management, row locking	07–11	inventory, orders, COD consistency
PostgreSQL outbox + scheduled bounded worker	10	durable events; no second competing event mechanism
PDFBox (license/version reviewed)	14	invoice and receipt PDFs
JUnit, Mockito, MockMvc, Security Test, Testcontainers	every phase	unit, HTTP, real PostgreSQL integration
Docker/Compose, GitHub Actions, JaCoCo, dependency/secret scanning	01 onward	isolated environment and CI
k6, OWASP ZAP, Prometheus/Grafana	16	load/security tests and operations


Manual DTO mapping initially; introduce MapStruct if repetition warrants. No Redis, Kafka, RabbitMQ, Elasticsearch, Kubernetes, native images or distributed tracing initially. Adopt only after measurement or multi-instance needs. Use a maintained Spring Boot release compatible with Java 21 from Spring Initializr, pin exact generated version and compatible library versions in pom.xml during Phase 01; do not guess release numbers or mix incompatible Boot major-version starters. Use jakarta.*, not legacy javax.persistence. Exact provider, hosting, library patches and compatibility checks remain Phase 01/affected-phase tasks.
5. Step 05 — Architecture
```mermaid
flowchart TD
  R[React browser] -->|HTTPS REST JWT| S[Spring Security]
  S --> C[Module controllers]
  C --> A[Application services and public module APIs]
  A --> P[Module owned repositories]
  P --> D[(PostgreSQL)]
  A --> O[Transactional outbox]
  O --> D
  D --> W[Bounded worker]
  W --> E[Notification and document adapters]
```
One process, one JAR, one relational database, one transaction manager. Package by feature, layers within module. Constructor injection; no controller-to-repository calls; no entities serialized to clients; cross-module access via public contracts and immutable DTOs/scalar IDs; database FKs across modules allowed. No cross-module JPA entity graphs. Critical synchronous work within a transaction; external I/O after commit via durable work. Do not create generic base services or empty packages unnecessarily.
6. Step 06 — Folder structure
laptophub-backend/
├── .github/workflows/ci.yml
├── .mvn/wrapper/
├── docs/
│   ├── BUSINESS_RULES.md
│   ├── LaptopHub_Phase_00_Final_Design.md
│   ├── LaptopHub_Backend_Implementation_Guide.md
│   ├── architecture/adr/
│   ├── database/
│   ├── api/
│   └── runbooks/
├── postman/
├── scripts/load/
├── src/main/java/com/laptophub/
│   ├── LaptopHubApplication.java
│   ├── config/
│   ├── common/
│   ├── security/
│   ├── exception/
│   ├── auth/
│   ├── user/
│   ├── address/
│   ├── category/
│   ├── brand/
│   ├── product/
│   ├── inventory/
│   ├── cart/
│   ├── order/
│   ├── payment/
│   ├── delivery/
│   ├── review/
│   ├── notification/
│   ├── warranty/
│   ├── returns/
│   ├── invoice/
│   ├── report/
│   └── audit/
├── src/main/resources/
│   ├── application.yml
│   ├── application-local.yml
│   ├── application-dev.yml
│   ├── application-prod.yml
│   ├── db/migration/
│   └── templates/
├── src/test/java/com/laptophub/ (mirror modules + architecture + integration)
├── src/test/resources/application-test.yml
├── .env.example
├── .gitignore
├── .dockerignore
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
Module template: api/ (public Java contracts and contract DTOs), controller/, service/, repository/, entity/, dto/request/, dto/response/, mapper/, enums/, event/ as needed. Only api and explicitly shared events may be imported by other modules. Infrastructure packages contain shared config, principal, error types, page response, validation, clock and correlation ID. Security uses framework JWT decoder rather than custom authentication filter. Detailed class trees in implementation guide §2 are retained except the overrides here. Add StockReservation, LaptopUnit, OrderUnit, CheckoutQuote, IdempotencyRecord, FulfillmentService, CashReconciliation, OtpChallenge, OutboxEvent, ProductReturn, Refund, InvoiceDocument as required; create only in their relevant phases.
7. Step 07 — Module dependency rules
Caller → allowed business dependencies (public APIs only):
Caller	Dependencies
auth	user, audit
user	audit
address	user
category, brand	audit
product	category, brand, inventory, audit
inventory	audit; no Java product dependency (FK only)
cart	product, inventory
payment	audit; no order Java dependency
delivery	user, audit; no order Java dependency
order	user, address, cart, product, inventory, payment, delivery, audit
review	order, product, audit
notification	user, public event contracts
warranty	order, product, audit
returns	order, payment, inventory, audit
invoice	order, payment
report	approved read-only SQL projections or public read contracts
audit	no business dependencies


Order-owned fulfillment facade coordinates shipment, completion, retry and terminal failure using delivery and payment APIs. Delivery HTTP endpoints may live in order's controller to avoid cycle. Returns coordinates approved unit disposition and refund; order does not depend on returns. Notification/invoice consume durable events without reverse dependency. Security uses account lookup interface in neutral infrastructure implemented by user; no auth/user/security cycle. ArchUnit tests verify no cycles and no imports of other modules' internal classes. Event contract imports must not create cycles; use shared typed event contracts where needed, not arbitrary shared business services.
8. Step 08 — Revised ER diagram
```mermaid
erDiagram
  ROLES ||--o{ USERS : role
  USERS ||--o{ USER_ADDRESSES : owns
  USERS ||--o{ AUTH_TOKENS : owns
  USERS ||--o{ OTP_CHALLENGES : verifies
  USERS ||--o| CARTS : owns
  CARTS ||--o{ CART_ITEMS : contains
  BRANDS ||--o{ PRODUCTS : identifies
  CATEGORIES ||--o{ PRODUCTS : groups
  PRODUCTS ||--|| PRODUCT_SPECIFICATIONS : describes
  PRODUCTS ||--o{ PRODUCT_IMAGES : has
  PRODUCTS ||--|| INVENTORY : stock
  INVENTORY ||--o{ INVENTORY_TRANSACTIONS : records
  PRODUCTS ||--o{ LAPTOP_UNITS : serials
  PRODUCTS ||--o{ CART_ITEMS : selected
  USERS ||--o{ ORDERS : places
  ORDERS ||--|{ ORDER_ITEMS : contains
  PRODUCTS ||--o{ ORDER_ITEMS : snapshot_source
  ORDERS ||--|| ORDER_ADDRESS_SNAPSHOTS : destination
  ORDERS ||--o{ STOCK_RESERVATIONS : reserves
  PRODUCTS ||--o{ STOCK_RESERVATIONS : reserved_product
  ORDERS ||--o{ ORDER_STATUS_HISTORY : tracks
  ORDER_ITEMS ||--o{ ORDER_UNITS : allocated
  LAPTOP_UNITS ||--o{ ORDER_UNITS : history
  ORDERS ||--|| PAYMENTS : due
  PAYMENTS ||--o| CASH_RECONCILIATIONS : handover
  ORDERS ||--o| DELIVERIES : fulfilled
  USERS ||--o{ DELIVERIES : assigned
  DELIVERIES ||--o{ DELIVERY_TRACKING : history
  DELIVERY_ZONES ||--o{ ORDERS : fee_source
  USERS ||--o{ REVIEWS : writes
  PRODUCTS ||--o{ REVIEWS : receives
  ORDER_ITEMS ||--o{ REVIEWS : evidence
  USERS ||--o{ NOTIFICATIONS : receives
  ORDER_UNITS ||--o| WARRANTIES : covered
  WARRANTIES ||--o{ WARRANTY_CLAIMS : claims
  ORDERS ||--o{ PRODUCT_RETURNS : returns
  PRODUCT_RETURNS ||--|{ RETURN_ITEMS : contains
  ORDER_UNITS ||--o{ RETURN_ITEMS : returned_unit
  PAYMENTS ||--o{ REFUNDS : refunds
  PRODUCT_RETURNS ||--o{ REFUNDS : authorizes
  ORDERS ||--o{ INVOICES : documents
```
Auxiliary tables: checkout_quotes, idempotency_records, outbox_events, audit_logs, delivery_assignment_history if separate from tracking, MFA/recovery credentials. AUTH_TOKENS in diagram is a logical group; physical tables below. Order address snapshot has no mutable-address dependency. Serial numbers identify physical units independently of SKU; unique normalized manufacturer/brand + serial combination, original display value retained. Historical order-unit links remain even if an inspected, genuinely brand-new unit is legally eligible to be sold again. Otherwise route to quarantine/non-sellable stock.
9. Step 09 — Database design and migration sequence
Use BIGINT IDs consistently (identity for ordinary entities, pooled sequences only where batching is justified); opaque random UUIDs for event/session/quote identifiers. NUMERIC(14,2) for LKR and BigDecimal in Java; reject excess precision, round explicitly HALF_UP only where calculation requires rounding, store currency LKR; use Instant/`timestamptz` UTC, Asia/Colombo display and report day boundaries. Use NOT NULL, FK, explicit indexes, unique/check constraints, string enums, optimistic version on mutable aggregates. Restrict deletes of historical records. Migrations incremental, no edit after application; no Flyway clean on real databases.
Version / phase	Tables and key contracts
V1 / 03	roles(id,name unique seeded fixed values), users(id,role_id FK, normalized email unique, full_name, password_hash, normalized phone, status, email_verified_at, phone_verified_at, credential_version, version, timestamps). Phone verified for account's current number; proposed unique verified phone across active customer accounts.
V2 / 03	refresh_tokens(user_id,session/family,hash unique,expiry,used/revoked_at), password_reset_tokens, email_verification_tokens, activation_tokens (purpose,hash unique,user_id,target,expiry,consumed_at), otp_challenges(user_id,purpose,target,digest,attempts,expiry,consumed_at), mfa_credentials(encrypted TOTP secret), recovery_codes(hash,used_at).
V3 / 03	audit_logs(actor_id nullable for system,action,resource_type/id,request_id,occurred_at,safe metadata); append-only application privilege.
V4 / 04	user_addresses(user_id,recipient,phone,address lines,city,district,province,postal_code,country=LK,is_default,version); partial unique default per user.
V5 / 05	categories and brands(id, normalized unique name, active, description as applicable, version).
V6 / 06	products(id,sku unique,brand_id,category_id,name,model,description,price>0,active,warranty_months/terms,version,created_at); product_specifications(product_id PK/FK,processor,ram_gb,storage_gb,storage_type,gpu,display_inches,resolution,os,battery); product_images(product_id,storage_key unique,display_order,primary flag), one primary per product.
V7 / 07	inventory(product_id unique,physical_quantity>=0,reserved_quantity>=0,reserved<=physical,version), inventory_transactions(product_id,operation,quantity>0,reference,actor,time), laptop_units(product_id,brand_id,serial_normalized,serial_display,status,unique brand/serial).
V8 / 08	carts(user_id unique,version,timestamps), cart_items(cart_id,product_id,quantity 1..5,unique cart/product); max 20 distinct enforced transactionally.
V9 / 09	delivery_zones(district_code unique,fee>=0,estimated_days,active,version); seed official district identifiers only after verifying list; no fictitious production fees.
V10 / 10	orders(order_number unique,user_id,zone_id,status,subtotal,delivery_fee,total_amount,placed_at,confirmed_at,version), order_items(order_id,product_id,name/sku/price/warranty snapshots,quantity,line_total), order_address_snapshots(order_id unique, immutable address), order_status_history(order_id,from/to,actor,reason,time), checkout_quotes(opaque id,user_id,cart version,canonical price/fee snapshot,expires_at), idempotency_records(user_id,operation,key,request_hash,order_id,unique triple).
V11 / 10	stock_reservations(order_id,product_id,quantity,status,expires_at,unique order/product), order_units(order_item_id,laptop_unit_id,assigned_at,released_at), prevent multiple active allocations of a unit with partial unique index.
V12 / 10	payments(order_id unique,method=COD,status,amount,collector_id,collected_at,version), cash_reconciliations(payment_id unique,amount,submitted_by,confirmed_by,confirmed_at,reference).
V13 / 10	outbox_events(event_id unique,type,payload,created_at,available_at,attempts,state,lease_until,last_error); consumer_deduplication(event_id,consumer unique pair).
V14 / 11	deliveries(order_id unique,staff_id,tracking_number unique,status,attempt_count 0..3,version,assigned_at,delivered_at), delivery_tracking(delivery_id,event,status,actor,reason,time).
V15 / 12	reviews(user_id,product_id,order_item_id,rating 1..5,comment,status,version,created_at,unique user/product).
V16 / 12	notifications(user_id,event_id,type,title,message,read_at,created_at,unique user/event/type). No business email/SMS delivery table required.
V17 / 13	warranties(order_unit_id unique,manufacturer,duration,starts_at,ends_at,terms_snapshot), warranty_claims(warranty_id,status,description,version,timestamps), warranty_claim_history.
V18 / 13	product_returns(order_id,status,reason,requested_at,version), return_items(return_id,order_unit_id,inspection,disposition), return_status_history, refunds(return_id,payment_id,amount,status,bank_reference,processed_by,processed_at,version), encrypted restricted payout details with retention policy.
V19 / 14	invoices(order_id,document_type,number unique,storage_key,issued_at,status,immutable snapshot), unique order/type for original invoice and receipt; separate numbered correction/credit records if applicable.
V20 / 15	measured report indexes/views only; do not add unused indexes.


This supersedes the provisional migration list and many-to-many role / key-value specification diagrams. Add timestamps and indexes during creation. SQL CHECK for subtotal + fee = total, line_total = quantity × unit_price, valid amounts/states. Cross-row totals and ownership use transactions, not invalid cross-table CHECK constraints. Public catalogue creation only enabled when inventory can be initialized in the same transaction; checkout only enabled after delivery/payment/refund-related invariants necessary for the released scope are tested. Migration numbers are planned; if a change is needed before first application, revise design; once applied use forward migrations.
State and concurrency contracts
- Order: ORDER_PLACED → CONFIRMED → PROCESSING → PACKED → SHIPPED → OUT_FOR_DELIVERY → DELIVERED. Pre-shipment CANCELLED with reason, including expiry/rejection. OUT_FOR_DELIVERY → DELIVERY_FAILED → OUT_FOR_DELIVERY for retry; third failure → RETURNING_TO_STORE → RETURNED_TO_STORE after physical receipt. Separate post-delivery return records; retain DELIVERED for original fulfilment and derive return summary.
- Payment: PENDING → COLLECTED only with delivery completion; PENDING → CANCELLED for pre-shipment cancellation; PENDING → FAILED on terminal noncollection after return-to-store resolution. Partial refunds use ledger, original payment stays COLLECTED; full verified refund → REFUNDED. Reconciliation is separate from payment status and records original gross collected amount.
- Delivery: PENDING_ASSIGNMENT → ASSIGNED → IN_TRANSIT → DELIVERED; IN_TRANSIT → DELIVERY_FAILED → ASSIGNED for retry, or RETURNING_TO_STORE → RETURNED_TO_STORE after third failure. Count failed attempts exactly once. Admin schedules next retry, no more than three attempts. No automatic retry without new assignment.
- Reservation: RESERVED → CONSUMED at shipment or RELEASED at cancellation/expiry. Lock order before transition; expire only ORDER_PLACED with deadline passed. Lock product inventory rows in ascending product ID, use conditional update (physical_quantity-reserved_quantity >= requested) and check affected count; rollback all on failure. Shipment decreases both counters. Stock adjustments cannot reduce physical below reserved. Maintain movement ledger in same transaction.
- Checkout: quote expires in 10 minutes, bound to user/cart version and current price/fee/address snapshot. Recheck authoritative values before placement; return 409 and fresh quote on change. Idempotency key scoped to actor and operation, request digest compared; same key returns original order, different request 409. Claim key transactionally with uniqueness; concurrent same-key requests wait/replay or get retryable conflict; do not query after an aborted PostgreSQL transaction without rollback. Lock cart and then product/inventory in deterministic order. Save order, reservation, payment, audit and outbox atomically; clear purchased cart. Do not call providers inside transaction. Retain successful order idempotency records with order history subject to privacy policy.
- Serial allocation: bind exactly one serial per shipped unit, active allocation unique; failed delivery/return disposition releases allocation only after inspection. Do not resell opened/used/damaged units as brand-new. Warranty starts at delivery unless manufacturer terms require earlier date; snapshot terms, honor applicable rights.
- Return: REQUESTED → UNDER_REVIEW → APPROVED → AWAITING_PRODUCT_RETURN → PRODUCT_RECEIVED → INSPECTED → REFUND_PENDING → REFUNDED → COMPLETED; REJECTED with reason or authorized non-refund resolution where legally appropriate. Seven days = 168 hours from delivery for ordinary request workflow, allow admin escalation for statutory exceptions. Prevent concurrent duplicate open/accepted returns per unit. Refund cap = collected minus already verified and pending authorized refunds; lock payment row. Item refunds use purchase unit price, original delivery fee once on eligible full seller-fault return (including prior partial refunds); statutory exceptions handled explicitly. Mark complete only with verified bank reference; never auto-send money.
10. Step 10 — REST API contract
All paths below are relative to /api/v1 except Actuator. JSON UTF-8, ISO-8601 UTC timestamps, LKR decimal money serialized without floating-point calculations on backend. Explicit immutable request/response DTOs, never raw entities or client-supplied actor IDs. Validate required fields and bounds; reject unknown privileged fields. Customer resources are owner-scoped. POST creation normally returns 201 with Location, reads 200, updates 200 or 204, deletes 204. Use Spring ProblemDetail (RFC 9457), stable machine code, status, safe detail, request ID and field errors; never stack trace. 400 invalid request, 401 unauthenticated, 403 role/eligibility denied, 404 missing/inaccessible resource, 409 state/stock/duplicate/stale quote conflict, 413 oversized payload, 415 unsupported media, 429 throttle with Retry-After. API docs and Postman examples maintained as each phase is implemented.
Phase	Method and path	Access / principal request and response
01	GET /actuator/health (outside API prefix)	public minimal status; no sensitive details
03	POST /auth/register	public: name,email,phone,password; creates customer, 201
03	POST /auth/login	public: email,password; token or MFA challenge
03	POST /auth/mfa/verify	public challenge-bound TOTP verification
03	POST /auth/refresh, /auth/logout	refresh cookie + CSRF; rotate/revoke session
03	POST /auth/forgot-password, /auth/reset-password	public generic recovery response; reset token,new password
03	POST /auth/email/verify, /auth/email/resend	verify token or own authenticated resend
03	POST /auth/phone/send-otp, /auth/phone/verify	authenticated own pending phone, challenge + OTP
03	POST /auth/activate	invitation token,new password
04	GET/PATCH /users/me; POST /users/me/change-password	authenticated own profile; contact changes require re-verification
04	GET /admin/users; PATCH /admin/users/{id}/status; POST /admin/delivery-staff	admin: pageable filters, status reason, staff invitation
04	GET/POST /addresses; GET/PATCH/DELETE /addresses/{id}	customer own address; recipient,verified phone, location/address fields
05	GET /categories, /brands; GET /categories/{id}, /brands/{id}	public catalogue roles: active only
05	POST /admin/categories, /admin/brands; PATCH/DELETE /admin/categories/{id}, /admin/brands/{id}	admin: create/edit/deactivate; no historical deletion
06	GET /products; GET /products/{id}	public catalogue roles: page,size,sort,q,brandId,categoryId,minPrice,maxPrice,ramGb,processor,storageGb,availability
06	GET /products/compare?ids=1,2,3	public, 2–4 distinct active products; aligned typed specs
06	POST /admin/products; PATCH/DELETE /admin/products/{id}	admin: SKU,brand/category,name,model,price,specs,warranty,active; DELETE deactivates
06	POST /admin/products/{id}/images; PATCH/DELETE /admin/products/{id}/images/{imageId}	admin multipart upload and primary/order updates
07	GET /admin/inventory; GET /admin/inventory/{productId}/transactions; POST /admin/inventory/{productId}/adjustments	admin: signed adjustment quantity, reason; append ledger
07	GET/POST /admin/inventory/{productId}/units	admin: serial records and inspection state; no unaudited movement
08	GET /cart; POST /cart/items; PATCH/DELETE /cart/items/{id}; DELETE /cart	customer own; productId,quantity; quantity updates absolute; response subtotal, availability
09	GET /delivery-zones; GET /admin/delivery-zones; PUT /admin/delivery-zones/{districtCode}	active locations to customer/guest; admin configures fee, estimate, active
09	POST /checkout/delivery-fee	customer own addressId; server calculates district fee
10	POST /checkout/quotes	customer: addressId; response quoteId, expiry, cart version, items, subtotal,fee,total
10	POST /orders	verified customer: quoteId, Idempotency-Key header; response order number, amount, status, payment pending
10	GET /orders; GET /orders/{id}; POST /orders/{id}/cancel	customer owned; cancellation reason and allowed state
10	GET /admin/orders; GET /admin/orders/{id}	admin, pageable and status/date filters
10	POST /admin/orders/{id}/confirm, /process, /pack, /cancel (same order path prefix)	admin state transitions, reason when cancelling
11	POST /admin/orders/{id}/ship	admin: verified serial assignments and delivery readiness; atomic shipment
11	POST /admin/orders/{id}/delivery-assignment	admin: staffId; assigns/reassigns within allowed state
11	GET /admin/deliveries; GET /admin/deliveries/{id}	admin read
11	GET /deliveries/assigned; GET /deliveries/{id}	staff assigned only
11	POST /deliveries/{id}/start, /fail, /complete	assigned staff: reason on fail, exact amount and collection confirmation on complete; no free-form status patch
11	POST /admin/deliveries/{id}/retry, /receive-return	admin: reschedule or physical return receipt and inspection disposition
11	GET /orders/{id}/tracking	customer own sanitized tracking history
11	POST /deliveries/{id}/cash-handover; POST /admin/payments/{id}/reconcile	assigned collector submits; admin verifies handover amount/reference
11	GET /admin/payments; GET /orders/{id}/payment	admin list; customer own payment status
12	GET /products/{id}/reviews; POST /products/{id}/reviews; PATCH /reviews/{id}	visible public reviews; customer verified delivered purchase, rating/comment
12	GET /admin/reviews; PATCH /admin/reviews/{id}/moderation	admin: visibility + reason only
12	GET /notifications; PATCH /notifications/{id}/read; POST /notifications/read-all	authenticated own; bounded batch or bulk owner-scoped update
13	GET /warranties; POST /warranties/{id}/claims; GET /warranty-claims/{id}	customer own warranty, unit and claim
13	GET /admin/warranty-claims; POST /admin/warranty-claims/{id}/transition	admin validated state/reason
13	POST /orders/{id}/returns; GET /returns; GET /returns/{id}	customer own: unit IDs, reason, evidence as permitted
13	GET /admin/returns; POST /admin/returns/{id}/transition; POST /admin/returns/{id}/inspection	admin state/inspection and disposition
13	POST /admin/returns/{id}/refunds; POST /admin/refunds/{id}/confirm	admin idempotent approval and verified manual transfer reference
14	GET /orders/{id}/documents; GET /documents/{id}/download	customer own or admin; private PDF download
15	GET /admin/dashboard; GET /admin/reports/{type}	admin: bounded date range, type allowlist, pageable rows
15	GET /admin/audit-logs	admin, cursor and date/type filters; append-only


Example catalogue response shape: { "items": [...], "page": 0, "size": 20, "totalElements": 123, "totalPages": 7 }; cursor endpoints use { "items": [...], "nextCursor": "opaque", "hasNext": true }. Default size 20, max 100; explicit query allowlists, stable ID tiebreaker. Order placement and cash completion must return server-generated status, never accept arbitrary amount/status. Use dedicated version/If-Match or expected-version fields for conflicting admin edits, with 409 on stale versions. Public product availability boolean/status, not exact physical/reserved inventory. Limit free text query to 100 characters; comparison max four. Default report range max 90 days for interactive queries; larger exports via bounded jobs when needed. Implement response and request schemas with examples in each phase, not speculative Java files now.
11. Step 11 — Security plan
Risk	Mandatory prevention / verification
SQL injection	JPA bind parameters and validated native queries; whitelist sort fields; no concatenated input
XSS	React escaped text, no unsanitized HTML, CSP on frontend, plain-text reviews; validate stored input
CSRF	Bearer access token in memory, refresh token in HttpOnly Secure SameSite cookie; CSRF token validation and origin checks for cookie endpoints including login/logout as applicable; no blanket disable
Broken access/IDOR	default-deny endpoint + role + owner/assignment queries; negative tests for every protected resource
JWT theft/replay	asymmetric RS256 keys outside Git, explicit algorithm, issuer/audience/exp/nbf checks, sub stable user ID, jti, credential version, session ID; validate current session/account per protected request
Password compromise	Argon2id via Spring Security (compatible crypto provider), benchmark work factor; min 15 chars for password-only, allow at least 64 chars, no arbitrary composition rules; reject compromised/common passwords, no logging
Refresh theft	opaque 256-bit random tokens, hash at rest, rotate in transaction, detect reuse and revoke family; client serializes refresh calls
Brute force	account and IP throttling with trusted proxy config, generic errors, progressive temporary lock, rate limit OTP/email/reset across resends and accounts; no permanent lock from attacker traffic
Mass assignment	explicit DTO allowlists; server-owned role, price, status, stock, actor and payment amount
Upload/path traversal	admin only; allow JPEG/PNG/WebP only if safe decoder supports; signature + actual decode, max 5 MiB per image, max 20 MiB request, max 20 megapixels, max 8 images/product; re-encode, strip metadata, generated object key; no SVG/executable or user path
SSRF	no arbitrary URL import; allowlisted provider hosts, timeouts, restricted redirects and outbound network
DoS/resource abuse	bounded pages, queries, uploads, worker pools and queues; gateway/WAF and upstream DDoS service before public launch
Secrets/data exposure	env or managed secrets, separate DB credentials, TLS, redact logs, no tokens/OTP/passwords/bank details, private PDF and restricted refund details
Privilege escalation	fixed roles, offline admin provisioning, current account status, TOTP admin MFA before launch, audit privileged activity
Dependency/configuration	maintained dependencies, automated SCA/secret scan, minimal Actuator exposure, disable dev endpoints and detailed errors in prod
Business abuse	stock locks, idempotency, verified checkout, exact COD, bounded refunds and state-machine enforcement


Selected security defaults
- Access token 15 min, refresh family absolute lifetime 7 days (no indefinite sliding lifetime), revoke on logout, password change/reset, disabling account or suspected reuse. Logout revokes session and access tokens referencing it. Keep access token in browser memory, not localStorage. For deployment prefer same-site frontend/API through reverse proxy; local exact CORS origins only, credential support only where required.
- OTP: owner-approved values above; keyed HMAC digest with separate secret and binding to challenge ID, account, purpose, normalized phone; constant-time compare, single-use. Resend invalidates prior challenge and does not reset aggregate attempt window. Proposed max 5 sends/hour/account and target, 10/day/target, risk-based IP limits; tune with real data. Verification attempt counters atomic. Email tokens cryptographically random, hashed, single-use, bound to target/purpose. Contact changes reset relevant verified status and revoke sessions where needed. Delivery contact uses verified account phone by default; another phone requires verification before checkout.
- Login baseline: throttle 5 failed attempts per account per 15 min and additional IP-based limits, with controlled recovery; do not reveal account existence. MFA challenge expires in 5 min, rate-limited, prevent replay of accepted TOTP time step. Staff/admin cannot self-register. Provisioning logs actor and time but never credentials.
- Use TLS everywhere in production, HSTS at HTTPS edge, CSP, nosniff, frame-ancestors, Referrer-Policy, no-store for auth and private sensitive responses. Secure trusted forwarding headers. Limit public health response to status; metrics restricted to internal monitoring.
- Dedicated migration DB account and restricted runtime account; no superuser/DDL on runtime. Encrypted backups and verified restores. Store bank data only as necessary, encrypt with managed keys; retention schedule and privacy process required before launch. Run security scans only against authorized local/staging targets.
- Prefer database-backed throttling for security-critical OTP/account counters, with bounded local Bucket4j for public endpoints during single-instance operation; shared gateway/distributed limiter required before multi-instance deployment. Password hash and crypto costs measured under load. No guarantee of absolute security.
12. Step 12 — Optimization plan
Technique	Where / how / check
Page pagination	product/admin orders/users/reports; count only when total needed; max 100, stable ID tie-break
Slice pagination	reviews and notification load-more, avoid total count
Keyset pagination	audit and long movement history ordered by (created_at,id) or (occurred_at,id), opaque cursor scoped to filters
Projection DTOs	catalogue list and report queries select necessary fields only; never serialize entities
Lazy relationships, fetch joins/entity graphs	avoid N+1; never paginate collection fetch join; two-step ID query or projections for to-many detail
Read-only transaction + OSIV disabled	service maps DTO inside transaction; do not assume readOnly enforces write prohibition
Indexes	FK columns; products(active,brand_id,price,id), products(active,category_id,price,id) as workload warrants; orders(user_id,placed_at DESC,id DESC), orders(status,placed_at), deliveries(staff_id,status), notifications(user_id,created_at DESC,id DESC), audit(occurred_at DESC,id DESC); use EXPLAIN ANALYZE on test data before adding extras
Search	parameterized normalized search + JPA Specification filters initially; pg_trgm/GIN or full-text search only after representative measurements; popularity = delivered unit count, aggregate without exposing buyer data
Cache	Caffeine bounded category/brand and district lookup caches, 10-minute TTL starting point, max 1000 entries per cache; evict after successful transaction; checkout always queries authoritative fee/price/stock, no private/critical stock cache
HikariCP	start max 10/min idle 2 local; connection timeout 5s, tune against DB connection limit and load; total pool budget across replicas
Batching	Hibernate JDBC batch size 25 only where ID strategy and measured workload support it; avoid huge persistence contexts, flush/clear chunks
Compression / ETag	JSON compression at server/edge for payloads over 2 KiB, ETag on stable public catalogue resources only when useful; never cache secrets or compress reflected secret-bearing responses unnecessarily
Async	bounded worker for durable notifications/invoice generation; retry with backoff, lease and idempotent consumers; no unbounded threads or external calls inside stock transaction
Image storage	object keys in DB, optimized thumbnails, CDN when deployed, private invoice links with short expiry or authenticated streaming
Locking	optimistic version for ordinary edits, conditional SQL for reservations, order/payment locks for transitions/refunds; deterministic lock ordering and bounded transient retry of entire transaction
Monitoring	Actuator/Micrometer, request correlation IDs, query counts, latency percentiles, error rates, JVM and pool metrics; no personal IDs as metric labels


Starting configuration (apply only when dependencies and selected Boot version support it): spring.jpa.open-in-view=false, spring.jpa.hibernate.ddl-auto=validate, spring.jpa.show-sql=false, spring.flyway.enabled=true, spring.flyway.clean-disabled=true, default page 20/max 100, multipart 5MB/20MB, graceful shutdown, health-only public management endpoints. Do not set a global prod profile or real secrets in source. Local tuning values are not production benchmarks. SRS target common API requests within 2 seconds under defined normal load; proposed test target p95 under 2s for typical read/checkout requests at 20 concurrent virtual users with 10k catalogue products and 100k historical orders, error rate under 1% excluding expected business rejections. Test with representative hardware/data; document baseline and adjust workload definition before production. Availability target 99.5% monthly is an operational goal, not a measured result.
13. Step 13 — Testing strategy and quality gates
Use JUnit/Mockito for business logic, MockMvc + Security Test for HTTP/role contracts, Testcontainers PostgreSQL for actual Flyway, constraints, locking and native SQL; no H2 substitute for PostgreSQL behavior. Architecture tests verify public API imports/no cycles. Use separate disposable container database, fake SMS/email/storage and fake clock; tests must fail closed if a production URL/profile is detected. Never use live provider credentials in tests. Use Maven Wrapper ./mvnw clean verify or Windows ./mvnw.cmd clean verify; configure Failsafe for integration tests and ensure CI actually runs them. Test migrations from empty and previous schema; no destructive migration on shared DB.
Phase	Minimum gate before next phase
01	Java/Maven build, local PG connection, clean isolated test setup, minimal health endpoint, Git commit
02	error/validation response tests, architecture checks, page bounds
03	register/login, bad token, expired token, OTP limits, refresh replay, disabled account, wrong roles, secret-free logging
04	own profile/address CRUD, other-account deny, single default, contact re-verification
05	duplicate names, deactivate rules, cache invalidation, admin-only writes
06	all filters/sorting/page bounds, comparison limits, N+1/query count, upload validation, inactive product hidden
07	concurrent last-unit reservation, no negative stock, stock ledger and rollback
08	cart uniqueness, 5-unit/20-product limits, ownership, invalid/inactive product
09	configured district fee, reject inactive/unconfigured zone, cache eviction
10	transactional checkout, same-key replay, conflicting key, stale quote, expiry/confirm race, cancel/ship race, rollback on stock/payment failure
11	assigned staff only, serial allocation, shipment once, cash exactly once, third failure terminal return, reconciliation
12	delivered-purchase review, rating range/uniqueness, reliable notification dedupe and retry
13	seven-day boundary, partial return unit ownership, inspection, concurrent refund cap, duplicate bank confirmation, warranty snapshot
14	invoice at shipment, paid receipt after collection, immutable PDF, unauthorized download denied
15	accurate gross/net/refund/reconciliation totals, timezone boundary, cursor stable, audit immutable
16	full workflow, security scan, load test, CI green, backup restore, staging deployment, release gates


Every module: migration → entity → repository → DTO → mapper → service → controller → security/optimization → automated tests → local Postman positive and negative tests → git diff → commit/push. Tests and audit are continuous, not postponed to final phase. CI verifies build/test and scans dependencies/secrets; block critical/high unaccepted findings and failed tests; coverage target initially 80% line coverage for core business services with meaningful branch/negative tests, not blanket proof of correctness. Record test output and benchmark measurements in docs/DEVELOPMENT_PROGRESS.md as implementation proceeds.
Requirement traceability
Original SRS FR ranges: 001–008 auth/user (03–04), 009–016 product (06–07), 017–020 category/brand (05), 021–028 search (06), 029–034 cart (08), 035–043 orders (10), 044–049 COD (10–11), 050–056 delivery (09–11), 057–062 inventory (07/10–11), 063–066 reviews (12), 067–070 notifications (12), 071–076 reports/admin (04/15). Additional approved warranty/returns/invoices covered in 13–14; audit starts 03 and querying 15. NFR-001 performance §12, 002–004 security §11, 005 availability §12/16, 006 duplicate protection §9, 007 scalability §12, 008–009 frontend responsiveness/browser acceptance outside backend, 010 DB integrity §9, 011 maintainability §5–7, 012 backup §11/16, 013 LKR §9, 014 privacy §11, 015 audit §3/9. Original BR numbering differs from consolidated BR-001–106; keep original SRS for traceability. Build precise individual test IDs during implementation.
14. Step 14 — Phase 00 closure and owner review
Step	Design status
01 Scope	Owner approved
02 Business rules	Owner approved; BUSINESS_RULES.md
03 Roles and permissions	Delegated design selected
04 Technology stack	Delegated design selected
05 Modular monolith	Designed
06 Folder structure	Designed
07 Module dependencies	Designed
08 ER diagram	Revised conceptual model
09 Database tables/constraints	Logical schema and migration plan designed
10 REST APIs	Endpoint contracts designed
11 Security	Threat/control plan designed
12 Optimization	Plan and proposed baselines designed
13 Testing	Test gates designed
14 Final review	Prepared for owner review at Phase 01


Design work complete at planning level. No need for additional selection forms. This is not final executable SQL, OpenAPI YAML, compiled Java, security certification or measured performance. Detailed field-level contracts, exact DDL and library compatibility are completed in their implementation phases before use. Review new delegated defaults: fixed admin provisioning, TOTP, token transport and revocation, Argon2id, PostgreSQL 17, ArchUnit not Spring Modulith initially, manual mapping, outbox, serial uniqueness, quote expiry, payment/failure states, refund allocation, limits, indexes and performance targets. Owner-approved business rules take precedence over proposals; if a conflict is discovered, stop affected work and reconcile explicitly.
Deferred inputs (do not invent)
- Actual district charges, delivery estimates, official district identifiers; admin configures rates, no production checkout for unconfigured district.
- Real SMS/email provider, credentials, delivery reliability and legal/consent settings; fake adapters for local tests, real verification before launch.
- Manufacturer warranty terms, serial format and inspection criteria, approved refund evidence and bank data retention. Confirm consumer, tax, invoice/receipt/credit-note and privacy obligations with qualified Sri Lankan professionals before commercial operation. No claim of current legal compliance.
- Hosting, storage provider, production DB capacity, backup retention/RPO/RTO, TLS, monitoring, WAF, incident response, commercial invoice/store details. Proposed initial operational targets for review: daily backup plus point-in-time recovery when available, RPO 24h maximum for backups (tighter for transactional store), RTO 4h; verify restore before release.
- Actual source repository, build and test output do not exist in this design task. Exact framework/dependency versions verified during Phase 01/affected module; no external credentials or production operations performed.
15. Phase 01 — Handover (do not implement until ready)
Your next manual task is project initialization only. Do not create every module at once.
1. Save this file, BUSINESS_RULES.md, SRS and implementation guide in your documentation folder. Review this design baseline, especially §14; note any changes before starting.
2. Check Java 21, IntelliJ, Git, PostgreSQL or Docker Desktop, pgAdmin/Postman. In PowerShell: java -version, git --version, docker --version (if Docker), psql --version (if CLI installed). Report missing tools; native PostgreSQL and Docker PostgreSQL are alternatives for local DB, Docker is needed for default Testcontainers setup.
3. Open https://start.spring.io/. Ask AI for compatible current stable Boot release and initial dependencies after checking your environment. Select Maven, Java, group/package com.laptophub, artifact laptophub-backend, name LaptopHub, JAR, Java 21. Foundation dependencies: Spring Web MVC, Data JPA, PostgreSQL Driver, Validation, Flyway (with PG support), Actuator, Spring Security and test support. Add exact version-compatible test dependencies; do not add all future libraries.
4. Download/extract, open in IntelliJ, verify SDK and Maven wrapper. Keep .env, actual secrets, .idea, target and local config overrides ignored. Create empty GitHub repo manually, review staged files before initial commit.
5. Create dedicated laptophub_local DB with local credentials, isolated Testcontainers test DB; no shared Supabase or production. Ask AI for exact local configuration and temporary secure default-deny SecurityFilterChain allowing only minimal health. Use explicit local profile, environment variables, no default prod secrets. Do not implement V1 users migration yet; it belongs to Phase 03. Empty schema foundation or no-op verification only as appropriate.
6. Run Maven verification, then local application with local profile; test GET http://localhost:8080/actuator/health in Postman. Expect minimal {"status":"UP"} when DB connects. Confirm other API routes are not exposed. Save output, git status/diff, initial commit and push after review.
7. Stop at Phase 01 gate and report actual results. Proceed to Phase 02 only after foundation works.
Suggested prompt for next conversation: "Start LaptopHub Phase 01 Step 01 only. I am coding manually on Windows. Use LaptopHub_Phase_00_Final_Design.md and give exact instructions, explain why, then wait for my command output before the next step."
16. Source reconciliation and official references
Sources: owner-approved scope and policy messages, BUSINESS_RULES.md v1.0, SRS-of-LaptopHub.pdf v1.1, LaptopHub_UML_and_Design_Diagrams(1).md v1.0, All Development Phase.txt, Prompt Make for Backend.txt, LaptopHub_Backend_Implementation_Guide.md v1.0. This document supersedes conflicting provisional designs: one role FK rather than join table; typed spec row; physical-minus-reserved accounting; in-app business notifications; revised delivery/payment lifecycle, verification, serial units and comparison; corrected auth migration timing and durable outbox. Existing files preserved as historical references. Design decisions after Step 02 are delegated recommendations, not independent owner confirmations. The detailed source guide remains useful where consistent with this baseline.

Official documentation to consult for selected versions: https://start.spring.io/ ; https://docs.spring.io/spring-boot/ ; https://docs.spring.io/spring-security/ ; https://docs.spring.io/spring-data/jpa/reference/ ; https://www.postgresql.org/docs/ ; https://documentation.red-gate.com/fd ; https://java.testcontainers.org/ ; https://www.archunit.org/ ; https://owasp.org/www-project-api-security/ ; https://owasp.org/www-project-application-security-verification-standard/ . These are implementation reference destinations, not a claim that current release versions were independently verified here.