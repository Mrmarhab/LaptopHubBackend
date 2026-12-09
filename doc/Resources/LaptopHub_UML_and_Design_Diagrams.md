# LaptopHub -- Software Design Diagrams

> **Project:** LaptopHub -- Laptop Selling E-commerce System\
> **Document type:** Software analysis and design reference\
> **Version:** 1.0\
> **Market:** Sri Lanka\
> **Currency:** LKR

------------------------------------------------------------------------

## 1. Document Purpose

This document contains the most relevant architecture, UML, database,
workflow, and deployment diagrams for LaptopHub. It is adapted for the
LaptopHub requirements; it does **not** copy the entities, technology
stack, or workflows of the unrelated reference website.

The diagrams are written in Mermaid so they can be previewed in
compatible Markdown viewers and edited as text.

### 1.1 Confirmed project decisions

-   Single-vendor online store.
-   New laptops only.
-   Customers must register and log in before placing an order.
-   Customers may add multiple laptops to one order.
-   Islandwide delivery within Sri Lanka.
-   Prices and order totals are in LKR.
-   Cash on Delivery (COD) is the only payment method in Version 1.
-   Delivery fees are based on the delivery location.
-   Customers may cancel an order before it is shipped.
-   Returns are allowed within 7 days, subject to the final return
    conditions.
-   Manufacturer warranty applies; warranty durations and claim
    conditions depend on each manufacturer/product.
-   Technology: React.js frontend, Java Spring Boot backend, PostgreSQL
    database, Spring Security with JWT, Git/GitHub, and Postman.

### 1.2 Modelling notes

-   These are **proposed design diagrams**, not observations of an
    already-running system.
-   `User` represents registered accounts. The account role
    distinguishes `CUSTOMER`, `ADMIN`, and `DELIVERY_STAFF`.
-   A separate payment gateway is intentionally excluded because Version
    1 uses COD only.
-   Email/SMS providers are not assumed. Notification delivery can be
    implemented through the channels selected during implementation.
-   The diagrams show the core scope. Detailed return, warranty,
    reporting, and notification workflows can be expanded when their
    business rules are finalized.
-   Names and statuses should be kept consistent across the SRS, API
    design, database schema, and implementation.

------------------------------------------------------------------------

## 2. System Context Diagram

**Purpose:** Shows LaptopHub, its main users, and the external systems
or infrastructure it communicates with.

``` mermaid
flowchart LR
    Customer[Customer]
    Admin[Admin]
    Delivery[Delivery Staff]

    subgraph LaptopHub["LaptopHub E-commerce System"]
        Frontend[React.js Web Application]
        Backend[Spring Boot REST API]
        Database[(PostgreSQL Database)]
    end

    Customer -->|Browse, cart, orders, tracking| Frontend
    Admin -->|Manage products, stock and orders| Frontend
    Delivery -->|View assignments, update delivery| Frontend

    Frontend -->|HTTPS REST requests / JWT| Backend
    Backend -->|Read and write data| Database
    Database -->|Query results| Backend
    Backend -->|JSON responses| Frontend
```

**Design notes:** - Customers, Admin, and Delivery Staff use the same
web application with role-based access. - The React frontend
communicates with the Spring Boot API. - The backend is responsible for
authorization, business rules, validation, calculations, and database
access. - PostgreSQL stores the application's persistent data. - COD
collection is performed physically by Delivery Staff; no online payment
gateway is part of Version 1.

------------------------------------------------------------------------

## 3. C4 Container Diagram

**Purpose:** Shows the major deployable/runtime parts of the proposed
system. This is a C4 architecture view, not a traditional UML diagram.

``` mermaid
flowchart TB
    subgraph Users["Users and Devices"]
        Customer[Customer Browser]
        Admin[Admin Browser]
        Staff[Delivery Staff Browser]
    end

    subgraph App["LaptopHub Application"]
        React["Frontend Container<br/>React.js"]
        API["Backend Container<br/>Java / Spring Boot REST API"]
        Security["Security Module<br/>Spring Security + JWT"]
        Services["Business Services<br/>User, Product, Cart, Order,<br/>Inventory, Delivery"]
        Repositories["Data Access Layer<br/>Spring Data JPA / Hibernate"]
    end

    DB[("Database Container<br/>PostgreSQL")]

    Customer -->|HTTPS| React
    Admin -->|HTTPS| React
    Staff -->|HTTPS| React
    React -->|REST / JSON / JWT| API
    API --> Security
    Security --> Services
    Services --> Repositories
    Repositories -->|SQL| DB
```

**Design notes:** - React is the presentation layer. - Spring Boot
exposes REST endpoints and coordinates application services. - Spring
Security validates authentication and enforces role-based permissions. -
Services implement business rules; repositories persist data through
JPA/Hibernate. - PostgreSQL is the system of record.

------------------------------------------------------------------------

## 4. Backend Component Diagram

**Purpose:** Shows the main logical components inside the Spring Boot
backend and their dependencies.

``` mermaid
flowchart TB
    Client[React Frontend]

    subgraph Backend["Spring Boot Backend"]
        Controllers["REST Controllers<br/>Auth, Product, Cart, Order,<br/>Admin, Delivery"]
        Security["Security Components<br/>JWT Filter, Security Config,<br/>UserDetailsService"]
        AuthService[AuthService]
        ProductService[ProductService]
        CartService[CartService]
        OrderService[OrderService]
        InventoryService[InventoryService]
        DeliveryService[DeliveryService]
        NotificationService[NotificationService]

        UserRepo[UserRepository]
        ProductRepo[ProductRepository]
        CartRepo[CartRepository]
        OrderRepo[OrderRepository]
        InventoryRepo[InventoryRepository]
        DeliveryRepo[DeliveryRepository]
    end

    DB[(PostgreSQL)]

    Client --> Controllers
    Controllers --> Security
    Controllers --> AuthService
    Controllers --> ProductService
    Controllers --> CartService
    Controllers --> OrderService
    Controllers --> DeliveryService

    OrderService --> InventoryService
    OrderService --> NotificationService
    DeliveryService --> NotificationService

    AuthService --> UserRepo
    ProductService --> ProductRepo
    CartService --> CartRepo
    OrderService --> OrderRepo
    InventoryService --> InventoryRepo
    DeliveryService --> DeliveryRepo

    UserRepo --> DB
    ProductRepo --> DB
    CartRepo --> DB
    OrderRepo --> DB
    InventoryRepo --> DB
    DeliveryRepo --> DB
```

**Design notes:** - Controllers handle HTTP requests and responses; they
should not contain complex business logic. - Services implement business
rules and coordinate repositories. - `OrderService` should coordinate
order creation and inventory reservation within a database
transaction. - `InventoryService` validates and updates stock. -
`DeliveryService` handles assignment and delivery status updates. -
Notification delivery should not cause an order transaction to become
inconsistent if an external notification provider is temporarily
unavailable.

------------------------------------------------------------------------

## 5. Use Case Diagram

**Purpose:** Shows the system functions available to each primary actor.

``` mermaid
flowchart LR
    Customer([Customer])
    Admin([Admin])
    Staff([Delivery Staff])

    subgraph System["LaptopHub – Laptop Selling E-commerce System"]
        UC1([Register Account])
        UC2([Login])
        UC3([Browse Laptops])
        UC4([Add Laptops to Cart])
        UC5([Place Order])
        UC6([Track Orders])

        UC7([Manage Laptops])
        UC8([Manage Categories])
        UC9([Manage Inventory])
        UC10([Manage Orders])

        UC11([View Assigned Deliveries])
        UC12([Deliver Laptops])
        UC13([Update Delivery Status])
        UC14([Confirm COD Cash Collection])

        UC15([Validate Stock])
        UC16([Calculate Order Total])
        UC17([Calculate Location-based Delivery Fee])
    end

    Customer --- UC1
    Customer --- UC2
    Customer --- UC3
    Customer --- UC4
    Customer --- UC5
    Customer --- UC6

    Admin --- UC7
    Admin --- UC8
    Admin --- UC9
    Admin --- UC10

    Staff --- UC11
    Staff --- UC12
    Staff --- UC13
    Staff --- UC14

    UC5 -. "<<include>>" .-> UC15
    UC5 -. "<<include>>" .-> UC16
    UC5 -. "<<include>>" .-> UC17
```

**Notes:** - The three primary actors are Customer, Admin, and Delivery
Staff. - The included checkout activities are mandatory supporting
behavior of placing an order. - The diagram intentionally focuses on the
requested core functions. - Login is required before checkout; the
detailed authentication check is shown in the activity and sequence
diagrams.

------------------------------------------------------------------------

## 6. Class Diagram

**Purpose:** Shows the main domain classes, their key attributes, and
relationships. This is a conceptual starting point for Java entity and
service design, not a final JPA implementation.

``` mermaid
classDiagram
    class User {
        +Long id
        +String fullName
        +String email
        +String passwordHash
        +String phone
        +UserStatus status
        +register()
        +updateProfile()
    }

    class Role {
        +Long id
        +String name
    }

    class Address {
        +Long id
        +String recipientName
        +String phone
        +String addressLine1
        +String addressLine2
        +String city
        +String district
        +String province
        +String postalCode
        +String country
        +Boolean isDefault
    }

    class Category {
        +Long id
        +String name
        +String description
        +Boolean active
    }

    class Brand {
        +Long id
        +String name
        +Boolean active
    }

    class Product {
        +Long id
        +String sku
        +String name
        +String description
        +BigDecimal price
        +String model
        +Boolean active
        +updateDetails()
    }

    class ProductImage {
        +Long id
        +String imageUrl
        +Boolean primaryImage
        +Integer displayOrder
    }

    class ProductSpecification {
        +Long id
        +String specificationName
        +String specificationValue
    }

    class Inventory {
        +Long id
        +Integer quantityAvailable
        +Integer quantityReserved
        +updateStock()
        +isAvailable()
    }

    class InventoryTransaction {
        +Long id
        +String transactionType
        +Integer quantity
        +String reference
        +LocalDateTime createdAt
    }

    class Cart {
        +Long id
        +LocalDateTime createdAt
        +addItem()
        +removeItem()
        +clear()
    }

    class CartItem {
        +Long id
        +Integer quantity
        +updateQuantity()
    }

    class Order {
        +Long id
        +String orderNumber
        +OrderStatus status
        +BigDecimal subtotal
        +BigDecimal deliveryFee
        +BigDecimal totalAmount
        +LocalDateTime placedAt
        +cancel()
    }

    class OrderItem {
        +Long id
        +String productNameSnapshot
        +String skuSnapshot
        +Integer quantity
        +BigDecimal unitPrice
        +BigDecimal lineTotal
    }

    class Payment {
        +Long id
        +PaymentMethod method
        +PaymentStatus status
        +BigDecimal amount
        +LocalDateTime collectedAt
        +recordCollection()
    }

    class Delivery {
        +Long id
        +String trackingNumber
        +DeliveryStatus status
        +LocalDateTime assignedAt
        +LocalDateTime deliveredAt
        +updateStatus()
    }

    class Review {
        +Long id
        +Integer rating
        +String comment
        +LocalDateTime createdAt
    }

    class Notification {
        +Long id
        +String title
        +String message
        +String type
        +Boolean read
        +LocalDateTime createdAt
    }

    User "0..*" -- "1..*" Role : assigned roles
    User "1" -- "0..*" Address : owns
    User "1" -- "0..1" Cart : has
    Cart "1" *-- "0..*" CartItem : contains
    CartItem "*" --> "1" Product : refers to

    Category "1" -- "0..*" Product : groups
    Brand "1" -- "0..*" Product : identifies
    Product "1" *-- "0..*" ProductImage : has
    Product "1" *-- "0..*" ProductSpecification : has
    Product "1" -- "1" Inventory : stock record
    Inventory "1" *-- "0..*" InventoryTransaction : movements

    User "1" -- "0..*" Order : places
    Address "1" -- "0..*" Order : delivery address
    Order "1" *-- "1..*" OrderItem : contains
    OrderItem "*" --> "1" Product : references
    Order "1" -- "1" Payment : payment record
    Order "1" -- "0..1" Delivery : delivery record
    User "0..1" -- "0..*" Delivery : assigned staff

    User "1" -- "0..*" Review : writes
    Product "1" -- "0..*" Review : receives
    User "1" -- "0..*" Notification : receives
```

**Important modelling decisions:** - A single `User` class with roles is
simpler than separate `Customer`, `Admin`, and `DeliveryStaff` entity
tables for this project. - A user may have more than one role if the
access policy permits it; otherwise enforce one role per account. -
`OrderItem` stores product name, SKU, and unit price snapshots so later
product edits do not change historical orders. - `Payment` is separate
from `Order`. For Version 1, `method` is COD and status starts as
`PENDING`. - `Delivery` records assignment and delivery progress. The
assigned staff member is a `User` with the `DELIVERY_STAFF` role. - The
exact mapping of `Role` (one-to-many or many-to-many) should match the
chosen authorization design.

------------------------------------------------------------------------

## 7. Entity Relationship Diagram (Database Design)

**Purpose:** Shows proposed PostgreSQL tables and their
primary-key/foreign-key relationships. This is a starting schema, not a
migration script.

``` mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : assigned
    USERS ||--o{ ADDRESSES : owns
    USERS ||--o| CARTS : has
    CARTS ||--o{ CART_ITEMS : contains
    PRODUCTS ||--o{ CART_ITEMS : selected

    CATEGORIES ||--o{ PRODUCTS : contains
    BRANDS ||--o{ PRODUCTS : identifies
    PRODUCTS ||--o{ PRODUCT_IMAGES : has
    PRODUCTS ||--o{ PRODUCT_SPECIFICATIONS : has
    PRODUCTS ||--|| INVENTORY : stock_record
    INVENTORY ||--o{ INVENTORY_TRANSACTIONS : records

    USERS ||--o{ ORDERS : places
    ADDRESSES ||--o{ ORDERS : destination
    ORDERS ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : referenced_by
    ORDERS ||--|| PAYMENTS : has
    ORDERS ||--o| DELIVERIES : fulfilled_by
    USERS ||--o{ DELIVERIES : assigned_to

    USERS ||--o{ REVIEWS : writes
    PRODUCTS ||--o{ REVIEWS : receives
    USERS ||--o{ NOTIFICATIONS : receives

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar phone
        varchar status
        timestamptz created_at
    }

    ROLES {
        bigint id PK
        varchar name UK
    }

    USER_ROLES {
        bigint user_id PK,FK
        bigint role_id PK,FK
    }

    ADDRESSES {
        bigint id PK
        bigint user_id FK
        varchar recipient_name
        varchar phone
        varchar address_line1
        varchar address_line2
        varchar city
        varchar district
        varchar province
        varchar postal_code
        varchar country
        boolean is_default
    }

    CATEGORIES {
        bigint id PK
        varchar name UK
        text description
        boolean active
    }

    BRANDS {
        bigint id PK
        varchar name UK
        boolean active
    }

    PRODUCTS {
        bigint id PK
        varchar sku UK
        bigint category_id FK
        bigint brand_id FK
        varchar name
        text description
        numeric price
        varchar model
        boolean active
        timestamptz created_at
    }

    PRODUCT_IMAGES {
        bigint id PK
        bigint product_id FK
        varchar image_url
        boolean primary_image
        int display_order
    }

    PRODUCT_SPECIFICATIONS {
        bigint id PK
        bigint product_id FK
        varchar specification_name
        varchar specification_value
    }

    INVENTORY {
        bigint id PK
        bigint product_id FK
        int quantity_available
        int quantity_reserved
        timestamptz updated_at
    }

    INVENTORY_TRANSACTIONS {
        bigint id PK
        bigint inventory_id FK
        varchar transaction_type
        int quantity
        varchar reference
        timestamptz created_at
    }

    CARTS {
        bigint id PK
        bigint user_id FK,UK
        timestamptz created_at
        timestamptz updated_at
    }

    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint product_id FK
        int quantity
        timestamptz added_at
    }

    ORDERS {
        bigint id PK
        varchar order_number UK
        bigint user_id FK
        bigint address_id FK
        varchar status
        numeric subtotal
        numeric delivery_fee
        numeric total_amount
        timestamptz placed_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint product_id FK
        varchar product_name_snapshot
        varchar sku_snapshot
        int quantity
        numeric unit_price
        numeric line_total
    }

    PAYMENTS {
        bigint id PK
        bigint order_id FK,UK
        varchar method
        varchar status
        numeric amount
        timestamptz collected_at
        bigint collected_by FK
    }

    DELIVERIES {
        bigint id PK
        bigint order_id FK,UK
        bigint delivery_staff_id FK
        varchar tracking_number UK
        varchar status
        timestamptz assigned_at
        timestamptz delivered_at
    }

    REVIEWS {
        bigint id PK
        bigint user_id FK
        bigint product_id FK
        int rating
        text comment
        timestamptz created_at
    }

    NOTIFICATIONS {
        bigint id PK
        bigint user_id FK
        varchar title
        text message
        varchar type
        boolean is_read
        timestamptz created_at
    }
```

**Database design notes:** - Use `NUMERIC`/`DECIMAL` for money, not
floating-point types. - Add database constraints for unique email, SKU,
order number, and appropriate foreign keys. - Add a check constraint so
quantities cannot be negative. - Consider a unique constraint on
`(cart_id, product_id)` and `(user_id, product_id)` for reviews if one
review per product per customer is required. - `PAYMENTS.order_id` is
unique for the one-payment-record-per-order Version 1 design. -
`DELIVERIES.order_id` is unique if each order has one delivery record.
If split shipments are later supported, revise this cardinality. - Store
the delivery address snapshot on the order or preserve an immutable
address snapshot so later address edits do not change an existing
order's destination. - A product should have one inventory record in
this initial design. Use inventory transactions to retain stock movement
history. - Add indexes to frequently queried foreign keys and fields
such as product name, category, brand, order number, user ID, and order
status as needed.

------------------------------------------------------------------------

## 8. Sequence Diagrams

Sequence diagrams show messages exchanged between actors and software
components over time. The following diagrams focus on important
LaptopHub use cases.

### 8.1 Customer Login

``` mermaid
sequenceDiagram
    actor Customer
    participant React as React Frontend
    participant Auth as AuthController
    participant Service as AuthService
    participant Repo as UserRepository
    participant DB as PostgreSQL
    participant JWT as JwtService

    Customer->>React: Enter email and password
    React->>Auth: POST /api/v1/auth/login
    Auth->>Service: authenticate(credentials)
    Service->>Repo: findByEmail(email)
    Repo->>DB: SELECT user by email
    DB-->>Repo: User record / no result
    Repo-->>Service: User details
    Service->>Service: Verify password hash

    alt Credentials valid and account active
        Service->>JWT: Generate access token
        JWT-->>Service: JWT
        Service-->>Auth: Authentication result + token
        Auth-->>React: 200 OK + token/user summary
        React-->>Customer: Show authenticated view
    else Invalid credentials or inactive account
        Service-->>Auth: Authentication failure
        Auth-->>React: 401/403 error
        React-->>Customer: Display safe error message
    end
```

### 8.2 Add Laptop to Cart

``` mermaid
sequenceDiagram
    actor Customer
    participant React as React Frontend
    participant Controller as CartController
    participant Service as CartService
    participant ProductRepo as ProductRepository
    participant CartRepo as CartRepository
    participant DB as PostgreSQL

    Customer->>React: Select laptop and quantity
    React->>Controller: POST /api/v1/cart/items
    Controller->>Service: addItem(userId, productId, quantity)
    Service->>ProductRepo: find active product
    ProductRepo->>DB: SELECT product
    DB-->>ProductRepo: Product details
    ProductRepo-->>Service: Product

    alt Product exists and is active
        Service->>CartRepo: Find or create customer's cart
        CartRepo->>DB: SELECT/INSERT cart
        DB-->>CartRepo: Cart
        Service->>CartRepo: Add/update cart item
        CartRepo->>DB: INSERT/UPDATE cart_items
        DB-->>CartRepo: Saved item
        Service-->>Controller: Updated cart summary
        Controller-->>React: 200 OK
        React-->>Customer: Display updated cart
    else Product unavailable
        Service-->>Controller: Validation error
        Controller-->>React: 400/404 response
        React-->>Customer: Display product unavailable message
    end
```

### 8.3 Place COD Order

``` mermaid
sequenceDiagram
    actor Customer
    participant React as React Frontend
    participant Controller as OrderController
    participant OrderService
    participant InventoryService
    participant DeliveryFeeService
    participant OrderRepo as OrderRepository
    participant PaymentRepo as PaymentRepository
    participant DB as PostgreSQL

    Customer->>React: Confirm checkout and address
    React->>Controller: POST /api/v1/orders
    Controller->>OrderService: placeOrder(userId, addressId)

    OrderService->>OrderService: Verify authenticated customer
    OrderService->>InventoryService: Validate and reserve requested quantities
    InventoryService->>DB: Lock/check inventory rows

    alt All items available
        DB-->>InventoryService: Stock available
        InventoryService-->>OrderService: Reservation successful
        OrderService->>DeliveryFeeService: Calculate fee(address)
        DeliveryFeeService-->>OrderService: Location-based fee
        OrderService->>OrderService: Calculate subtotal and total in LKR
        OrderService->>OrderRepo: Save order and item snapshots
        OrderRepo->>DB: INSERT order and order_items
        DB-->>OrderRepo: Saved order
        OrderService->>PaymentRepo: Create COD payment as PENDING
        PaymentRepo->>DB: INSERT payment
        DB-->>PaymentRepo: Saved payment
        OrderService->>OrderService: Commit transaction
        OrderService-->>Controller: Order confirmation
        Controller-->>React: 201 Created + order number
        React-->>Customer: Display order confirmation
    else One or more items unavailable
        InventoryService-->>OrderService: Stock validation failure
        OrderService->>OrderService: Roll back transaction
        OrderService-->>Controller: Stock conflict
        Controller-->>React: 409 Conflict
        React-->>Customer: Show unavailable item(s)
    end

    Note over PaymentRepo,DB: COD payment remains PENDING until cash is collected at delivery.
```

### 8.4 Admin Processes and Ships an Order

``` mermaid
sequenceDiagram
    actor Admin
    participant React as React Frontend
    participant Controller as AdminOrderController
    participant Service as OrderService
    participant Repo as OrderRepository
    participant DB as PostgreSQL

    Admin->>React: Open pending orders
    React->>Controller: GET /api/v1/admin/orders
    Controller->>Service: getOrders()
    Service->>Repo: find orders for admin view
    Repo->>DB: SELECT orders
    DB-->>Repo: Order list
    Repo-->>Service: Order list
    Service-->>Controller: Order list
    Controller-->>React: 200 OK
    React-->>Admin: Display orders

    Admin->>React: Confirm selected order
    React->>Controller: PATCH /api/v1/admin/orders/{id}/status
    Controller->>Service: confirmOrder(orderId)
    Service->>Repo: Update order status
    Repo->>DB: UPDATE status = CONFIRMED
    DB-->>Repo: Updated
    Service-->>Controller: Updated order
    Controller-->>React: 200 OK

    Admin->>React: Mark order packed and assign staff
    React->>Controller: Assign delivery and mark SHIPPED
    Controller->>Service: assignDeliveryAndShip(...)
    Service->>Repo: Save delivery assignment and order status
    Repo->>DB: Persist assignment and SHIPPED status
    DB-->>Repo: Saved
    Controller-->>React: 200 OK
    React-->>Admin: Show shipment confirmation
```

### 8.5 Delivery and COD Cash Collection

``` mermaid
sequenceDiagram
    actor Staff as Delivery Staff
    participant React as React Frontend
    participant Controller as DeliveryController
    participant Service as DeliveryService
    participant PaymentService
    participant DB as PostgreSQL
    actor Customer

    Staff->>React: Open assigned delivery
    React->>Controller: GET /api/v1/deliveries/assigned
    Controller->>Service: getAssignedDeliveries(staffId)
    Service->>DB: Read assigned deliveries
    DB-->>Service: Delivery details
    Service-->>Controller: Assigned deliveries
    Controller-->>React: 200 OK
    React-->>Staff: Display delivery details

    Staff->>Customer: Attempt delivery
    alt Delivery successful and cash received
        Staff->>React: Confirm delivery and cash collection
        React->>Controller: POST /api/v1/deliveries/{id}/complete
        Controller->>Service: completeDelivery(deliveryId, staffId, cashReceived)
        Service->>Service: Verify assignment and required amount
        Service->>PaymentService: Record COD collection
        PaymentService->>DB: Set payment status COLLECTED and collector/time
        PaymentService-->>Service: Collection recorded
        Service->>DB: Set delivery and order status DELIVERED
        DB-->>Service: Statuses saved
        Service-->>Controller: Completion result
        Controller-->>React: 200 OK
        React-->>Staff: Show completed delivery
    else Delivery unsuccessful
        Staff->>React: Record delivery failure
        React->>Controller: PATCH /api/v1/deliveries/{id}/status
        Controller->>Service: markDeliveryFailed(deliveryId, reason)
        Service->>DB: Save DELIVERY_FAILED status and reason
        DB-->>Service: Saved
        Service-->>Controller: Failure recorded
        Controller-->>React: 200 OK
        Note over Service,DB: Order must not be marked DELIVERED and COD payment must remain PENDING.
    end
```

------------------------------------------------------------------------

## 9. Activity Diagrams

Activity diagrams show the workflow and decision points in a business
process.

### 9.1 Main Order-to-Delivery Workflow

``` mermaid
flowchart TD
    Start((Start)) --> A[Customer opens LaptopHub]
    A --> B[Browse and select laptops]
    B --> C[Add one or more laptops to cart]
    C --> D[Proceed to checkout]
    D --> E{Customer logged in?}

    E -->|No| F[Register or login]
    F --> G{Authentication successful?}
    G -->|No| F
    G -->|Yes| H[Select delivery address]
    E -->|Yes| H

    H --> I[Submit checkout request]
    I --> J[System validates cart and stock]
    J --> K{All items available?}
    K -->|No| L[Show unavailable items]
    L --> C
    K -->|Yes| M[Calculate subtotal]
    M --> N[Calculate location-based delivery fee]
    N --> O[Calculate final total in LKR]
    O --> P[Show COD order summary]
    P --> Q{Customer confirms order?}

    Q -->|No| C
    Q -->|Yes| R[Create order and order items]
    R --> S[Create COD payment record: PENDING]
    S --> T[Reserve/update inventory]
    T --> U[Generate order number]
    U --> V[Admin reviews order]
    V --> W{Can order be fulfilled?}

    W -->|No| X[Update order to appropriate cancellation/rejection status]
    X --> Y[Notify customer]
    Y --> End1((End))

    W -->|Yes| Z[Admin confirms and prepares order]
    Z --> AA[Pack laptops]
    AA --> AB[Assign delivery staff]
    AB --> AD{Customer requests cancellation before shipment?}
    AD -->|Yes| AE[Cancel order and release reserved stock]
    AE --> AF[Update customer]
    AF --> End2((End))
    AD -->|No| AC[Mark order SHIPPED]
    AC --> AG[Delivery staff receives assignment]

    AG --> AH[Attempt delivery]
    AH --> AI{Delivery successful?}
    AI -->|No| AJ[Record DELIVERY_FAILED]
    AJ --> AK[Notify admin and customer]
    AK --> AL[Admin arranges retry or resolution]
    AL --> AG

    AI -->|Yes| AM[Hand over laptop]
    AM --> AN[Collect COD cash]
    AN --> AO{Cash received and verified?}
    AO -->|No| AP[Do not mark payment collected or order delivered]
    AP --> AK
    AO -->|Yes| AQ[Record payment as COLLECTED]
    AQ --> AR[Mark delivery and order DELIVERED]
    AR --> AS[Notify customer]
    AS --> End3((End))
```

**Workflow rules:** - Stock must be validated before the order is
created. - Order creation and stock reservation should be handled
consistently, preferably in one transaction. - COD payment starts as
`PENDING`. - `COLLECTED` is recorded only after actual cash collection
is confirmed. - A failed delivery must not be recorded as a successful
delivery. - Cancellation is permitted only before the order is shipped.
The cancellation request must be checked against the current order
status to prevent a race with shipment.

### 9.2 Authentication Workflow

``` mermaid
flowchart TD
    Start((Start)) --> A[Customer opens login page]
    A --> B[Enter email and password]
    B --> C[Submit login request]
    C --> D[Backend validates request]
    D --> E{Account exists and is active?}
    E -->|No| F[Return authentication error]
    F --> B
    E -->|Yes| G[Verify password hash]
    G --> H{Password correct?}
    H -->|No| F
    H -->|Yes| I[Generate JWT]
    I --> J[Return token and user details]
    J --> K[Frontend stores authentication state securely]
    K --> L[Allow role-authorized functions]
    L --> End((End))
```

------------------------------------------------------------------------

## 10. State Machine Diagrams

State diagrams show the lifecycle of an entity and the events that cause
it to move from one state to another.

### 10.1 Order Lifecycle

``` mermaid
stateDiagram-v2
    [*] --> ORDER_PLACED

    ORDER_PLACED --> CONFIRMED: Admin confirms
    ORDER_PLACED --> CANCELLED: Cancel before shipment / cannot fulfill

    CONFIRMED --> PROCESSING: Preparation begins
    CONFIRMED --> CANCELLED: Customer cancels before shipment

    PROCESSING --> PACKED: Items packed
    PROCESSING --> CANCELLED: Customer cancels before shipment

    PACKED --> SHIPPED: Handover to delivery process
    PACKED --> CANCELLED: Customer cancels before shipment

    SHIPPED --> OUT_FOR_DELIVERY: Delivery run begins
    OUT_FOR_DELIVERY --> DELIVERY_FAILED: Delivery attempt fails
    DELIVERY_FAILED --> OUT_FOR_DELIVERY: Retry delivery
    OUT_FOR_DELIVERY --> DELIVERED: Successful delivery and completion

    CANCELLED --> [*]
    DELIVERED --> [*]
```

**Important:** The application must enforce the cancellation rule in
backend logic. Once the order is `SHIPPED`, customer cancellation is no
longer permitted through the normal cancellation workflow. Return
requests after delivery are a separate process and are not the same as
cancellation.

### 10.2 COD Payment Lifecycle

``` mermaid
stateDiagram-v2
    [*] --> PENDING: COD order created
    PENDING --> COLLECTED: Delivery staff confirms cash received
    PENDING --> PENDING: Delivery failed / retry required
    COLLECTED --> [*]
```

**Important:** The order being placed, confirmed, packed, or shipped
does not mean that the COD payment has been collected. Only actual cash
collection changes the payment status to `COLLECTED`.

### 10.3 Delivery Lifecycle

``` mermaid
stateDiagram-v2
    [*] --> PENDING_ASSIGNMENT
    PENDING_ASSIGNMENT --> ASSIGNED: Admin assigns delivery staff
    ASSIGNED --> IN_TRANSIT: Staff starts delivery
    IN_TRANSIT --> DELIVERY_FAILED: Attempt unsuccessful
    DELIVERY_FAILED --> ASSIGNED: Retry scheduled / reassigned
    IN_TRANSIT --> DELIVERED: Customer receives laptop and COD is collected
    DELIVERED --> [*]
```

------------------------------------------------------------------------

## 11. Deployment Diagram

**Purpose:** Shows a proposed deployment arrangement for the React,
Spring Boot, and PostgreSQL application. Actual hosting providers and
infrastructure are intentionally left unspecified.

``` mermaid
flowchart TB
    subgraph ClientDevices["Client Devices"]
        Browser1[Customer Browser]
        Browser2[Admin Browser]
        Browser3[Delivery Staff Browser]
    end

    subgraph Hosting["Application Hosting Environment"]
        Web["Web Hosting / Static File Server<br/>React Build"]
        App["Application Runtime<br/>Java + Spring Boot"]
    end

    subgraph DataHosting["Database Environment"]
        DB[("PostgreSQL Database")]
        Backup[("Database Backup Storage")]
    end

    Browser1 -->|HTTPS| Web
    Browser2 -->|HTTPS| Web
    Browser3 -->|HTTPS| Web
    Web -->|HTTPS REST API + JWT| App
    App -->|Database connection| DB
    DB -->|Scheduled backups| Backup
```

**Deployment notes:** - Use HTTPS in production. - Keep database
credentials and JWT secrets outside source control. - The PostgreSQL
database should not be publicly accessible unless protected by strict
network controls. - Configure automated backups and test restoration. -
Hosting provider, reverse proxy, containerization, and CI/CD are
deployment decisions to finalize later.

------------------------------------------------------------------------

## 12. Data Flow Diagram (Level 0)

**Purpose:** Gives a high-level view of the information exchanged
between external actors, the application, and its data stores. A Data
Flow Diagram is a structured analysis diagram, not a UML diagram.

``` mermaid
flowchart LR
    Customer[Customer]
    Admin[Admin]
    Staff[Delivery Staff]

    System((LaptopHub System))

    D1[(Users and Addresses)]
    D2[(Products and Inventory)]
    D3[(Carts)]
    D4[(Orders and Order Items)]
    D5[(Payments and Deliveries)]

    Customer -->|Registration, login, browsing, cart and order requests| System
    System -->|Product information, cart, order confirmation and tracking| Customer

    Admin -->|Product, category, inventory and order updates| System
    System -->|Admin dashboard and order information| Admin

    Staff -->|Delivery updates and cash collection confirmation| System
    System -->|Assigned deliveries and delivery details| Staff

    System <--> D1
    System <--> D2
    System <--> D3
    System <--> D4
    System <--> D5
```

------------------------------------------------------------------------

## 13. Important Business Rules Shared Across Diagrams

  ---------------------------------------------------------------------
  Area                               Rule
  ---------------------------------- ----------------------------------
  Account                            Only authenticated customers can
                                     place orders.

  Product                            Only new laptops are sold in
                                     Version 1.

  Cart                               A customer can add multiple
                                     laptops and quantities to a cart.

  Stock                              The backend validates stock; stock
                                     must never become negative.

  Pricing                            The backend calculates prices and
                                     totals; do not trust totals sent
                                     by the browser.

  Delivery fee                       Calculated using the configured
                                     delivery location/zone rules.

  Currency                           Store and display money in LKR
                                     using decimal database types.

  Order items                        Preserve product name, SKU, and
                                     unit-price snapshots at purchase
                                     time.

  COD                                Payment status begins as
                                     `PENDING`.

  Cash collection                    Delivery Staff confirms cash
                                     collection at delivery; only then
                                     set payment to `COLLECTED`.

  Cancellation                       Customer cancellation is allowed
                                     only before the order is shipped.

  Delivery failure                   A failed delivery must not mark
                                     the order as `DELIVERED` or
                                     payment as `COLLECTED`.

  Access control                     Customers can access only their
                                     own carts, addresses, and orders.

  Admin                              Admin functions require an
                                     authorized admin role.

  Delivery Staff                     Delivery Staff can view/update
                                     only deliveries assigned to them,
                                     subject to authorization rules.

  Warranty                           Manufacturer warranty applies;
                                     product-specific duration and
                                     claim procedure must be recorded.

  Returns                            Return requests must be submitted
                                     within 7 days; eligibility
                                     conditions still need final
                                     definition.
  ---------------------------------------------------------------------

------------------------------------------------------------------------

## 14. Items to Finalize Before Database Implementation

The diagrams intentionally avoid inventing details that have not yet
been confirmed. Finalize these business rules before writing migrations:

1.  **Delivery fee zones:** Define whether the fee is based on district,
    province, postal code, or another delivery-zone table, and set the
    LKR fee for each zone.
2.  **Stock reservation timing:** Decide whether stock is reserved at
    order creation and how long an unconfirmed order may hold stock.
3.  **Order rejection:** Define which statuses and reasons are used if
    Admin cannot fulfill an order.
4.  **Delivery retries:** Define the maximum attempts and what happens
    after repeated delivery failure.
5.  **COD reconciliation:** Define how collected cash is handed over and
    reconciled by the store.
6.  **Returns:** Define eligible conditions, who approves a return,
    collection logistics, and whether a COD refund is handled in cash or
    another approved process.
7.  **Warranty:** Define how manufacturer warranty duration and proof of
    purchase are recorded, and how warranty claims are tracked.
8.  **Reviews:** Decide whether only customers with a delivered order
    may review a laptop.
9.  **Notifications:** Decide which events require in-app, email, or SMS
    notifications.
10. **User roles:** Decide whether one account can hold multiple roles
    or exactly one role.

------------------------------------------------------------------------

## 15. Recommended Design and Development Order

1.  Finalize the SRS and business rules.
2.  Review the System Context and C4 Container diagrams.
3.  Finalize the Use Case Diagram.
4.  Finalize the Activity Diagrams for core workflows.
5.  Finalize the Sequence Diagrams for key API use cases.
6.  Review the Class Diagram.
7.  Finalize the ER Diagram and constraints.
8.  Design REST API endpoints and request/response DTOs.
9.  Implement authentication and role-based authorization.
10. Implement product catalogue, cart, checkout, orders, inventory, and
    delivery.
11. Test business rules, authorization, stock concurrency, order
    transactions, and COD collection.
12. Prepare deployment, backups, monitoring, and maintenance.

------------------------------------------------------------------------

## 16. Diagram Legend

  Mermaid notation   Meaning
  ------------------ -------------------------------------------------------------
  `-->`              Directed flow or relationship
  `-.->`             Dashed relationship, often used for UML dependency notation
  `||--o{`           One-to-many relationship in an ER diagram
  `*--`              Composition in a class diagram
  `--`               Association in a class diagram
  `[*]`              Initial or final state in a state machine
  `((Start))`        Initial/final node style in a flowchart
  `{Decision?}`      Decision point in a flowchart
  `PK`               Primary key
  `FK`               Foreign key
  `UK`               Unique key

## 17. Scope and Accuracy Disclaimer

This document is a proposed design for the LaptopHub project based on
the requirements currently confirmed. It is not evidence of an
implemented system. Review the diagrams against the final SRS and update
all related diagrams together whenever a business rule or database
decision changes.
