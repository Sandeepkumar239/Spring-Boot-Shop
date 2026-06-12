# spring-shop

A small, runnable Spring Boot application — the backend of a tiny online shop — built to demonstrate, in one codebase, the concepts asked in most Spring Boot interviews.

```
Java 17  |  Spring Boot 3.3.4  |  Maven  |  H2 (dev) / Postgres (prod)
```

---

## What is this, in plain English?

Imagine a very small online shop, like a much-tinier Amazon. This project is the **backend** — the brain behind the shop. It doesn't have a website you can see; it's a service that a website or a phone app would talk to over the internet to do things like log in, view products, and place orders.

If you've ever seen a shop where:

- You sign up with an email and password.
- You browse a list of items.
- You add things to a cart and check out.
- You get an order confirmation.
- An admin can add new products to the catalog.

...then you already understand what this project does. It's the **server-side code** that makes all of that work.

---

## What can people do with it?

The app has three "kinds of users":

| Who | What they can do |
|---|---|
| **Anyone** (no login) | Browse the product catalog, see prices, check stock |
| **Logged-in customers** | Place orders, view their own orders, cancel an order, get a refund of stock |
| **Admins** | Everything above, plus add new products, update prices, delete products |

Two demo accounts are created automatically when you start the app:

| Email | Password | Role |
|---|---|---|
| `admin@shop.local` | `admin123` | ADMIN |
| `alice@shop.local` | `alice123` | USER (regular customer) |

And the catalog comes pre-loaded with 5 demo products (mouse, keyboard, monitor, cable, coffee mug — one deliberately out of stock for testing).

---

## The big picture

This is what the app looks like from the outside:

```
   ┌──────────────────┐    HTTP/JSON     ┌─────────────────────────────────────┐
   │     Client       │ ───────────────► │         Spring Boot App             │
   │ (curl, browser,  │                  │                                     │
   │  mobile app, ...)│ ◄─────────────── │  Controllers → Services → DB Layer  │
   └──────────────────┘                  │                                     │
                                         │   Security · Cache · Events · AOP   │
                                         └────────────┬────────────┬───────────┘
                                                      │            │
                                              ┌───────▼──────┐ ┌───▼───────────┐
                                              │  Email mock  │ │  H2 (dev) /   │
                                              │ (background) │ │  Postgres     │
                                              └──────────────┘ └───────────────┘
```

- **Clients** (a browser, a phone app, or a `curl` command) talk to the app via simple HTTP requests carrying JSON.
- The **Spring Boot app** handles the request, checks the user's identity, applies business rules, and reads/writes a database.
- The **database** stores customers, products, orders, and order items.
- A simulated **email service** runs on a background thread to send order confirmations (doesn't actually send real emails — just logs them).

---

## End-to-end example: Alice buys 2 wireless mice

This is what happens, step by step, when Alice places an order.

### As a story

1. Alice opens her shopping app and **logs in** with her email + password.
2. The app verifies her password and gives her a **JWT token** — a kind of digital wristband that proves who she is on every later request.
3. Alice **browses the products**. The app reads them from the database (or from its in-memory cache if it has read them recently).
4. Alice taps "Place order: 2 wireless mice." The app's order service:
   - Starts a database transaction.
   - Confirms there's enough stock.
   - Decreases the stock count by 2.
   - Creates an order with one line item.
   - Commits — all of those changes succeed together, or none do.
5. The app immediately tells Alice "Order placed!" and a **background thread** sends her a confirmation email — so she doesn't have to wait for the email to be sent.
6. Alice can later **view her order**, see the total, and cancel it if she wants.

### As a sequence diagram

```mermaid
sequenceDiagram
    actor Alice
    participant App as Spring Boot App
    participant DB as Database
    participant Mail as Email (async)

    Alice->>App: POST /api/auth/login (email + password)
    App->>DB: find customer by email
    DB-->>App: customer + hashed password
    Note over App: verify password (BCrypt)<br/>sign a JWT token (1h validity)
    App-->>Alice: 200 OK + JWT token

    Alice->>App: POST /api/orders (with JWT)
    Note over App: validate JWT,<br/>check user role
    Note over App: begin database transaction
    App->>DB: load product, check stock
    DB-->>App: product + version
    Note over App: decrease stock,<br/>build order with items
    App->>DB: commit (UPDATE stock, INSERT order, INSERT items)
    Note over App: publish OrderPlacedEvent
    App-->>Alice: 201 Created (order details)

    Note over App,Mail: AFTER commit, on background thread
    App-->>Mail: OrderPlacedEvent
    Mail->>Mail: send confirmation email (mock)
```

The point of the sequence diagram is that **the customer doesn't wait** for the email to be sent — that happens in the background, on a separate thread, after the database transaction has safely committed.

---

## What happens behind the scenes (the magic)

These are the "invisible" things the app does on most requests. You don't have to write code for them every time — they're applied automatically through Spring's built-in machinery.

| Concern | What it does | Why it matters |
|---|---|---|
| **Authentication** | Verifies the JWT on every protected request | Stops random people from placing orders as Alice |
| **Authorization** | Checks roles (`USER` vs `ADMIN`) per endpoint | Stops Alice from creating new products |
| **Validation** | Rejects bad input (missing fields, negative quantities, invalid email) | Returns clear error messages instead of crashing |
| **Transactions** | Groups DB changes so they all succeed or all roll back | Prevents bugs like "stock decreased but order never saved" |
| **Optimistic locking** | Detects two people editing the same product at the same time | Prevents one update silently overwriting another |
| **Caching** | Remembers frequently-read products in memory | Faster responses, less database load |
| **Logging (AOP)** | Logs the duration of every "interesting" method automatically | Helps you debug and measure performance without polluting code |
| **Events + Async** | Email is sent on a background thread after the order commits | The customer's response is fast, the email never blocks the API |
| **Scheduled jobs** | A timer runs in the background to check inventory daily | Routine work happens without anyone asking |
| **Outbound HTTP + retry** | Calls an external currency-rate API; retries 3× if it fails | One flaky API doesn't break your app |
| **Health checks** | Exposes `/actuator/health` for monitoring tools | A load balancer or Kubernetes can know if the app is alive |
| **Metrics** | Counts orders, latencies, JVM stats in a Prometheus-friendly format | Ops teams can build dashboards and alerts |

---

## Tech stack

| Layer | Tech |
|---|---|
| Language / build | Java 17, Maven |
| Framework | Spring Boot 3.3.4 |
| Web | Spring Web (MVC), Bean Validation |
| Persistence | Spring Data JPA, Hibernate |
| Database | H2 in-memory (dev), PostgreSQL (prod) |
| Security | Spring Security 6, OAuth2 Resource Server (JWT, HS256) |
| Caching | Spring Cache + Caffeine |
| Cross-cutting | Spring AOP |
| Async / events | `@Async` + `ApplicationEventPublisher` + `@TransactionalEventListener` |
| Scheduling | `@Scheduled` (cron + fixedRate) |
| Outbound HTTP | `WebClient` (Reactor Netty) |
| Resilience | Resilience4j (`@Retry` with fallback) |
| Observability | Spring Boot Actuator + Micrometer (Prometheus) |
| Testing | JUnit 5, Mockito, `@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest`, spring-security-test |

---

## Run it

In 30 seconds:

```bash
mvn spring-boot:run
```

Then open `http://localhost:8080` — a green "Server is up" landing page lists the main URLs.

- **Step-by-step walkthrough** (build, test, login, place order, verify async/events, Postgres, troubleshooting) → [**GETTING_STARTED.md**](./GETTING_STARTED.md)
- **Postman collection + environment** (21 ready-to-run requests, auto-saved tokens, built-in assertions) → [`postman/`](./postman/) (import **both** files for `{{baseUrl}}` to resolve)
- **Inspect the database manually** (H2 console, schema tour, 8 sample queries, Postgres + psql/GUI options) → [**DATABASE.md**](./DATABASE.md)

---

## Project layout

The code is organized as **package-by-layer** (controller / service / repository / etc.), strictly using 8 packages:

```
src/main/java/com/interviewprep/shop/
├── ShopApplication.java
├── controller/       AuthController, OrderController, ProductController
├── service/          AuthService, OrderService, ProductService,
│                     EmailService, LowStockReportScheduler, ExchangeRateClient
├── repository/       CustomerRepository, OrderRepository, ProductRepository
├── entity/           Auditable, Customer, Order, OrderItem, Product
├── dto/              AuthDtos, OrderDtos, ProductDtos, OrderPlacedEvent
├── config/           AppProperties, AsyncConfig, CachingConfig, DataSeeder,
│                     InventoryHealthIndicator, JpaConfig, SchedulingConfig,
│                     SecurityConfig, WebClientConfig
├── exception/        BusinessException, NotFoundException, GlobalExceptionHandler
└── util/             LogExecution, LoggingAspect
```

---

## What concept lives where

Use this table as a study map: each row links an interview concept to the file that demonstrates it.

| Concept | File / class |
|---|---|
| `@SpringBootApplication` | `ShopApplication.java` |
| `@ConfigurationProperties` + validation | `config/AppProperties.java` |
| Profiles (`dev` / `prod`) | `application.yml` + `application-prod.yml` |
| Constructor injection | every `*Service`, `*Controller` |
| REST + DTOs | `controller/ProductController.java`, `controller/OrderController.java` |
| Bean Validation (`@Valid`) | `dto/*Dtos.java` records |
| Global exception handling | `exception/GlobalExceptionHandler.java` |
| Spring Data JPA | `repository/ProductRepository.java`, `repository/OrderRepository.java` |
| Entity relationships (`@OneToMany`) | `entity/Order.java`, `entity/OrderItem.java` |
| `@EntityGraph` (N+1 fix) | `repository/OrderRepository.findWithItemsById` |
| JPA auditing | `entity/Auditable.java` + `config/JpaConfig.java` |
| Optimistic locking (`@Version`) | `entity/Product.java` |
| `@Transactional` | `service/OrderService.placeOrder`, `service/ProductService.create` |
| Spring Security 6 + JWT | `config/SecurityConfig.java`, `service/AuthService.java` |
| `@PreAuthorize` (method security) | `controller/ProductController` (create/update/delete) |
| AOP (`@Around` + custom annotation) | `util/LogExecution.java`, `util/LoggingAspect.java` |
| Caching (`@Cacheable` / Caffeine) | `config/CachingConfig.java`, `service/ProductService.java` |
| Actuator + custom `HealthIndicator` | `config/InventoryHealthIndicator.java` |
| Micrometer counter | `service/OrderService` (`shop.orders.placed`) |
| Data seeding on startup | `config/DataSeeder.java` (`CommandLineRunner`) |
| `@Async` + custom `TaskExecutor` | `config/AsyncConfig.java`, `service/EmailService.java` |
| `@EnableScheduling` + `@Scheduled` (cron + fixedRate) | `config/SchedulingConfig.java`, `service/LowStockReportScheduler.java` |
| Spring Events + `@TransactionalEventListener(AFTER_COMMIT)` | publisher: `service/OrderService.placeOrder`, consumer: `service/EmailService`, event: `dto/OrderPlacedEvent` |
| WebClient (outbound HTTP) | `config/WebClientConfig.java`, `service/ExchangeRateClient.java` |
| Resilience4j `@Retry` + fallback | `service/ExchangeRateClient.java`, config in `application.yml` |
| Unit test (Mockito) | `test/.../service/ProductServiceUnitTest.java` |
| `@DataJpaTest` slice | `test/.../repository/ProductRepositoryDataJpaTest.java` |
| `@WebMvcTest` slice | `test/.../controller/ProductControllerWebMvcTest.java` |
| Full `@SpringBootTest` | `test/.../ShopIntegrationTest.java` |

---

## Interview prep workflow

The companion file `INTERVIEW_QA.md` has 78 questions organized by difficulty (Basic → Easy → Medium → Advanced), each with a short, plain-English answer.

The recommended loop:

1. **Read** a few Q&A entries from `INTERVIEW_QA.md`.
2. **Open the referenced file** in this codebase and trace how the concept is actually wired.
3. **Break things on purpose** and watch what fails:
   - Remove `@Transactional` from `service/OrderService.placeOrder` → see partial stock decrement when an order fails.
   - Comment out `@PreAuthorize` on `controller/ProductController.create` → see a regular USER create a product.
   - Remove the `@Version` annotation from `entity/Product.java` → see lost updates on concurrent edits.
   - Self-invoke a `@Cacheable` method in `service/ProductService` → see why the cache stops working.
4. **Run `mvn test`** after each change to watch the failing assertions, then revert.
5. **Explain each concept out loud** as if to an interviewer — that's the final test of understanding.

This learn-by-breaking loop is by far the fastest way to internalize the concepts.
