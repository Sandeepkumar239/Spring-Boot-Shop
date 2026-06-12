# Spring Boot Interview Q&A — mapped to this codebase

Questions are grouped by difficulty:

- 🟢 **Basic** — Day-1 fundamentals. Every junior interview asks these.
- 🟡 **Easy** — Common annotations and patterns used in nearly every Spring Boot app.
- 🟠 **Medium** — Deeper understanding. Common 2-YOE+ follow-ups.
- 🔴 **Advanced** — Senior-leaning. Often used to differentiate strong candidates.

Each answer is kept simple. When the concept lives in this project, the file path is mentioned so you can read the real code.

---

## 🟢 BASIC — the foundations

### Q1. What is Spring Boot, and how is it different from Spring Framework?

Spring Framework is the core library (DI, AOP, MVC, etc.). Spring Boot is Spring Framework **plus** opinionated defaults, auto-configuration, an embedded server, and "starter" dependencies.

Plain English: with plain Spring you spend a day wiring up XML, a `DispatcherServlet`, a `DataSource`, a `ViewResolver`, etc. With Spring Boot you add one dependency (`spring-boot-starter-web`), write a `main` method, and you already have an app running on `http://localhost:8080`.

### Q2. What is `@SpringBootApplication`?

A single annotation that bundles three other annotations together:

- `@Configuration` — tells Spring "this class declares beans."
- `@EnableAutoConfiguration` — turns on Spring Boot's "guess what the user wants based on what's on the classpath."
- `@ComponentScan` — tells Spring to scan this package and its sub-packages for `@Component`, `@Service`, `@Repository`, `@Controller`.

See `ShopApplication.java`.

### Q3. What is a Spring Boot starter?

A **starter is a small POM (dependency)** that pulls in everything you need for one feature. For example:

- `spring-boot-starter-web` → brings in Spring MVC, Jackson, embedded Tomcat.
- `spring-boot-starter-data-jpa` → brings in Hibernate, JPA, a transaction manager.

So instead of adding 10 dependencies by hand, you add one starter and Spring Boot does the math.

See `pom.xml`.

### Q4. What is Inversion of Control (IoC)?

Normally, *your code* decides when to create an object: `new ProductRepository()`. With IoC, **you tell the framework what you need**, and the framework decides when/how to create it and gives it to you.

In Spring, the IoC container is just a big map of objects (called *beans*). You ask for what you need, the container hands it over.

### Q5. What is Dependency Injection (DI)?

DI is *how* IoC happens. Instead of creating dependencies yourself, you declare them — and Spring "injects" them into your class.

```java
@Service
public class ProductService {
    private final ProductRepository repo;
    public ProductService(ProductRepository repo) {   // Spring injects this
        this.repo = repo;
    }
}
```

Every service in this project uses this pattern.

### Q6. What is a Spring Bean?

A bean is just **any Java object that the Spring container manages for you**. Spring creates it, wires its dependencies, and decides when to destroy it.

You mark a class as a bean by putting `@Component` (or `@Service`, `@Repository`, `@Controller`) on it, OR by writing a `@Bean` method inside a `@Configuration` class.

### Q7. Difference between `@Component`, `@Service`, `@Repository`, `@Controller`?

Behind the scenes they all do the same thing — register the class as a Spring bean. The differences are:

- `@Component` — generic; use when nothing more specific applies.
- `@Service` — marks the class as business logic (just a label for readability).
- `@Repository` — marks a data-access class AND translates DB exceptions into Spring's `DataAccessException`.
- `@Controller` / `@RestController` — registers the class as a web handler.

Use the most specific one — it documents intent.

### Q8. Difference between `@Bean` and `@Component`?

- `@Component` goes **on a class** you wrote. Spring scans for it and creates a bean.
- `@Bean` goes **on a method** inside a `@Configuration` class. You return the object yourself.

Use `@Bean` when:
- You don't own the class (e.g. creating a `WebClient` from the Spring library).
- You need custom construction logic.

See `config/WebClientConfig.java` (uses `@Bean`) vs `service/ProductService.java` (uses `@Service`).

### Q9. What is `application.yml` (or `application.properties`)?

The default configuration file Spring Boot looks for at startup. You put your settings here (database URL, port, JWT secret, etc.) instead of hard-coding them.

YAML vs properties is just **format preference** — same engine. YAML is nicer for nested config.

See `src/main/resources/application.yml`.

### Q10. How does Spring Boot run a web server without me configuring one?

Spring Boot ships with an **embedded server** (Tomcat by default) packaged inside your fat JAR. When you run `java -jar app.jar`, Spring Boot starts Tomcat in the same process — no external Tomcat install needed.

You can swap to Jetty or Undertow by changing the dependency.

### Q11. What is `@RestController`?

A shortcut for `@Controller + @ResponseBody`. Every method returns the **response body directly** (serialized to JSON by Jackson), instead of returning a view name.

Use it for REST APIs. See `controller/ProductController.java`.

### Q12. `@RequestParam` vs `@PathVariable` vs `@RequestBody` — what's the difference?

- `@PathVariable` — value comes from the **URL path**: `/products/{id}` → `@PathVariable Long id`.
- `@RequestParam` — value comes from the **query string**: `?q=mouse` → `@RequestParam String q`.
- `@RequestBody` — value comes from the **HTTP request body** (usually JSON), deserialized into an object.

All three are used in `controller/ProductController.java`.

### Q13. What is a `JpaRepository`?

A Spring Data interface that gives you `save()`, `findById()`, `findAll()`, `deleteById()`, paging, and sorting **for free** — you just declare the interface, Spring generates the implementation at runtime.

```java
public interface ProductRepository extends JpaRepository<Product, Long> { }
```

See `repository/ProductRepository.java`.

### Q14. Authentication vs Authorization?

- **Authentication** — *Who are you?* (e.g., logging in with email + password)
- **Authorization** — *What are you allowed to do?* (e.g., only ADMINs can delete products)

This app handles authentication via JWT login, and authorization via `@PreAuthorize`.

### Q15. What is auto-configuration?

When Spring Boot starts, it looks at what's on your classpath and **automatically configures beans** it thinks you'll need. For example:

- You added `spring-boot-starter-data-jpa` + the H2 driver → Spring Boot auto-configures a `DataSource`, `EntityManagerFactory`, and `TransactionManager` for you.

You can override anything by defining your own bean.

---

## 🟡 EASY — annotations & common patterns

### Q16. Constructor vs setter vs field injection — which should you use?

**Always constructor injection.** Why:

- Required dependencies are present at creation time — no half-built beans.
- Fields can be `final` (immutable, thread-safe).
- Circular dependencies fail loudly at startup instead of mysteriously at runtime.
- You can test the class with `new ProductService(mockRepo)` — no Spring needed.

Field injection (`@Autowired` on a field) is considered an anti-pattern today.

### Q17. What are Bean scopes?

A scope decides **how many instances** of a bean exist:

- `singleton` (default) — **one instance** per Spring context, shared by everyone.
- `prototype` — **a brand new instance** every time someone asks for it.
- `request` — one per HTTP request (web only).
- `session` — one per HTTP session (web only).
- `application` — one per ServletContext (rare).

All beans in this project are singletons.

### Q18. `@Value` vs `@ConfigurationProperties` — when do I use which?

- `@Value("${app.port:8080}")` — quick way to inject **one** property into a field.
- `@ConfigurationProperties(prefix = "app")` — binds a **whole group** of related properties into a type-safe object, with validation, IDE completion, and nesting support.

For anything more than one or two properties, prefer `@ConfigurationProperties`.

See `config/AppProperties.java`.

### Q19. What are Spring profiles?

A way to **load different config for different environments** (dev, test, prod). Two parts:

- Files: `application-dev.yml`, `application-prod.yml` are loaded *on top of* `application.yml` when that profile is active.
- Beans: `@Profile("prod")` includes a bean only in the `prod` profile.

Activate by setting `spring.profiles.active=prod`, env var `SPRING_PROFILES_ACTIVE`, or CLI `--spring.profiles.active=prod`.

See `application.yml` (dev) + `application-prod.yml` (prod with Postgres).

### Q20. How do I return different HTTP status codes from a controller?

Three options:

1. **`ResponseEntity`** — most flexible: status + headers + body. Used in `ProductController.create` to return `201 Created` with a `Location` header.
2. **`@ResponseStatus(HttpStatus.CREATED)`** — declarative, on a method or an exception class.
3. **Throw an exception** that's handled by `@RestControllerAdvice`.

### Q21. How does Bean Validation work on a controller?

- **Request body:** put `@Valid @RequestBody` on the parameter; validation annotations (`@NotBlank`, `@Size`, `@Email`, etc.) on the DTO are enforced. Failure → `MethodArgumentNotValidException` → `400 Bad Request`.
- **Path / query params:** put `@Validated` on the controller class, and constraints (`@Positive`, `@Min`) on the parameter. Failure → `ConstraintViolationException`.

Both are mapped to RFC 7807 `ProblemDetail` in `exception/GlobalExceptionHandler.java`.

### Q22. What is `@RestControllerAdvice` and why use it?

It's `@ControllerAdvice + @ResponseBody`. You write `@ExceptionHandler` methods in this class that catch exceptions thrown by **any controller** and turn them into clean JSON error responses.

Without it, your controllers would be full of try/catch blocks.

See `exception/GlobalExceptionHandler.java`.

### Q23. What is `@Transactional` and what does it do?

Put it on a method (or class) and Spring wraps the method in a database transaction: begin → run → commit on success, **rollback on RuntimeException**.

```java
@Transactional
public Order placeOrder(...) {
    decreaseStock(product, qty);   // step 1
    orderRepo.save(order);          // step 2
}
```

If step 2 fails, step 1 is automatically rolled back — they happen as a single unit. See `service/OrderService.placeOrder`.

### Q24. What is `@Cacheable`?

Put it on a method, and Spring stores the return value in a cache **keyed by the method arguments**. Next call with the same arguments → returns the cached value, the method body is skipped.

```java
@Cacheable(value = "products", key = "#id")
public Product getById(Long id) { ... }
```

See `service/ProductService.getById` (cached with Caffeine). Use `@CacheEvict` to remove entries when data changes.

### Q25. `FetchType.LAZY` vs `EAGER` — which one should I use?

**Always LAZY** for `@OneToMany`, `@ManyToOne`, etc.

- LAZY = "fetch the related data only when I actually access it."
- EAGER = "always fetch it" — leads to loading huge object graphs you didn't want, and N+1 problems.

When you do need related data, fetch it explicitly with `@EntityGraph` or `JOIN FETCH`.

See `entity/Order.customer` (`FetchType.LAZY`).

### Q26. What's the difference between a derived query, `@Query`, and a native query?

- **Derived query** (e.g. `findByEmail(String email)`) — Spring Data parses the method name into JPQL. Best for simple queries.
- **`@Query` (JPQL)** — write your own query in JPQL when the method name gets ugly. Database-independent.
- **`@Query(value = "...", nativeQuery = true)`** — raw SQL when you need DB-specific features (window functions, hints).

All three are shown in `repository/ProductRepository.java`.

### Q27. What replaced `WebSecurityConfigurerAdapter` in Spring Security 6?

It's gone. You now expose a **`SecurityFilterChain` `@Bean`** from a `@Configuration` class, configured with a fluent lambda DSL.

See `config/SecurityConfig.filterChain`.

### Q28. Why is the API "stateless"?

`SessionCreationPolicy.STATELESS` tells Spring Security not to create an `HttpSession`. Every request must carry its own credentials (the JWT in the `Authorization` header).

Advantage: **horizontal scaling** — any server instance can serve any request because there's no in-memory session to share.

### Q29. `@PreAuthorize` vs URL-based rules vs `@Secured`?

- **URL-based** (`authorizeHttpRequests`) — coarse, by path + method. Easy for "everyone can GET /api/products."
- **`@PreAuthorize("hasRole('ADMIN')")`** — method-level, can use SpEL expressions referencing arguments (`#id == principal.id`).
- **`@Secured`** — legacy, no SpEL. Avoid in new code.

This project uses URL rules for broad strokes + `@PreAuthorize` for admin-only product operations.

### Q30. What is AOP and what problem does it solve?

**Aspect-Oriented Programming** lets you write **cross-cutting code once** (logging, transactions, security, caching) and apply it to many methods declaratively, without copying the same code everywhere.

Under the hood: `@Transactional`, `@Cacheable`, `@PreAuthorize` are all AOP. We also wrote our own — see `util/LoggingAspect.java`.

### Q31. What is Spring Cache abstraction?

A unified way to use a cache: `@Cacheable` / `@CachePut` / `@CacheEvict` on methods + a `CacheManager` bean.

The big benefit: you can swap **Caffeine** (in-memory) for **Redis** (distributed) without changing any service code — just change the `CacheManager` bean.

See `config/CachingConfig.java`.

### Q32. `@Cacheable` vs `@CachePut` vs `@CacheEvict`?

- `@Cacheable` — if cached, return cached value; else run the method and cache the result.
- `@CachePut` — **always** run the method; then store the result (good for updates where you want fresh data cached).
- `@CacheEvict` — remove from cache (use `allEntries = true` to clear the whole cache).

### Q33. What is Spring Boot Actuator?

A starter that exposes **operational endpoints**: `/actuator/health`, `/info`, `/metrics`, `/env`, `/beans`, `/mappings`, etc. Use them for monitoring, debugging, and ops.

You can plug in your own checks via `HealthIndicator`, `InfoContributor`, or `@Endpoint`.

### Q34. What is `@Async`?

Put `@Async` on a method, and Spring runs it **on a different thread** instead of blocking the caller. Combined with `@EnableAsync`, it's the simplest way to do background work.

```java
@Async
public void sendEmail(...) { /* runs on background thread */ }
```

See `service/EmailService.onOrderPlaced`. Caller returns immediately; the email is sent in the background.

### Q35. What is `@Scheduled`?

Put `@Scheduled` on a method to make Spring run it **automatically on a timer**. Three flavors:

- `@Scheduled(fixedRate = 60_000)` — every 60 seconds (regardless of how long the task takes).
- `@Scheduled(fixedDelay = 60_000)` — wait 60 seconds **after** the last run finishes.
- `@Scheduled(cron = "0 0 9 * * MON-FRI")` — Unix cron expression.

You also need `@EnableScheduling` somewhere. See `service/LowStockReportScheduler.java`.

### Q36. WebClient vs RestTemplate vs RestClient — what's the difference?

All three call other HTTP services from your app.

- **`RestTemplate`** — old, synchronous, **in maintenance mode**. Don't use in new code.
- **`WebClient`** — reactive (non-blocking). Can be used synchronously via `.block()`. From Spring 5.
- **`RestClient`** — new in Spring 6.1 / Boot 3.2. Synchronous fluent API. The modern replacement for `RestTemplate`.

This project uses `WebClient`. See `config/WebClientConfig.java` and `service/ExchangeRateClient.java`.

---

## 🟠 MEDIUM — deeper understanding

### Q37. How does auto-configuration actually work under the hood?

When Spring Boot starts:

1. It reads `META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports` from every JAR on the classpath. Each line is an `@Configuration` class.
2. For each one, it evaluates **`@Conditional...`** annotations:
   - `@ConditionalOnClass(DataSource.class)` — only activate if `DataSource` is on classpath.
   - `@ConditionalOnMissingBean` — only activate if the user hasn't already provided this bean.
   - `@ConditionalOnProperty(...)` — only activate when a property is set.
3. Those that survive are loaded as configurations, creating beans.

This is why adding H2 to your `pom.xml` magically gives you a `DataSource`.

### Q38. Full Spring bean lifecycle?

1. Spring instantiates the bean (calls constructor).
2. Injects dependencies (setter / field after construction; constructor deps were already there).
3. Calls "aware" interfaces: `BeanNameAware`, `ApplicationContextAware`, etc.
4. Calls `BeanPostProcessor.postProcessBeforeInitialization()`.
5. Runs `@PostConstruct` → `InitializingBean.afterPropertiesSet()` → init-method.
6. Calls `BeanPostProcessor.postProcessAfterInitialization()` — **this is where AOP proxies are created**.
7. Bean is ready and usable.
8. On shutdown: `@PreDestroy` → `DisposableBean.destroy()` → destroy-method.

`config/DataSeeder.java` is a `CommandLineRunner` — it runs **after** step 7 for all beans.

### Q39. What is property precedence (where do my settings come from)?

When the same property is defined in multiple places, the **highest in this list wins**:

1. Command-line args (`--app.port=9000`)
2. `SPRING_APPLICATION_JSON` environment variable
3. OS environment variables (`APP_PORT=9000`)
4. `application-{profile}.yml` (active profile)
5. `application.yml`
6. `@PropertySource` files
7. Defaults inside `@Value` (`@Value("${app.port:8080}")`)

Useful for: overriding the JWT secret via env var in prod without touching the YAML.

### Q40. What is relaxed binding?

Spring Boot lets you write the same property in different styles and they all bind to the same field:

- `app.jwt.ttl-seconds` (kebab-case in YAML)
- `app.jwt.ttlSeconds` (camelCase)
- `APP_JWT_TTLSECONDS` (env var)
- `app.jwt.TTL_SECONDS`

All point to `AppProperties.Jwt.ttlSeconds`. Great because OS env vars usually have to be UPPER_SNAKE_CASE.

### Q41. What is `ProblemDetail`?

Spring 6's implementation of **RFC 7807** — a standard JSON shape for HTTP error responses:

```json
{ "type": "...", "title": "Validation error", "status": 400,
  "detail": "...", "instance": "...", "errors": { "email": "must be valid" } }
```

It replaces custom-shaped error DTOs with a well-known format clients can rely on.

See `exception/GlobalExceptionHandler.java`.

### Q42. How does pagination work in Spring Data?

Your controller method takes a `Pageable` parameter, and Spring Data resolves `?page=0&size=20&sort=name,asc` into it automatically. Return a `Page<T>` and Jackson serializes content + total elements + total pages.

See `controller/ProductController.list`.

### Q43. What is the N+1 problem and how do you fix it?

The N+1 problem: loading **1 parent + N children** takes 1 query for the parent plus 1 separate query per child (N + 1 round trips to the DB).

Fixes:

- **`@EntityGraph(attributePaths = {"items", "items.product"})`** — Spring Data loads everything in one JOIN. See `repository/OrderRepository.findWithItemsById`.
- **`JOIN FETCH`** in JPQL — same idea, written explicitly.
- **`@BatchSize`** — Hibernate coalesces lazy loads into one `IN (...)` query.

### Q44. Transaction propagation levels — what do they mean?

`@Transactional(propagation = ...)` controls what happens when a transactional method is called from another transactional method:

- **`REQUIRED`** (default) — join the existing transaction, or create a new one if none.
- **`REQUIRES_NEW`** — suspend the existing transaction, start a fresh one (useful for audit logs that must commit even if the outer tx rolls back).
- **`MANDATORY`** — must already be in a transaction; throws if not.
- **`SUPPORTS`** — join if there is one, otherwise run non-transactionally.
- **`NOT_SUPPORTED`** — suspend any active transaction and run without one.
- **`NEVER`** — throws if there's already a transaction.
- **`NESTED`** — savepoint-based nested transaction (DB support required).

### Q45. Why doesn't `@Transactional` work when I call my own method?

Because Spring AOP uses **proxies**. When you do `this.foo()`, you're calling the underlying object directly — bypassing the proxy — so the `@Transactional` advice never runs.

Same pitfall applies to `@Cacheable`, `@Async`, `@PreAuthorize`.

Fixes:
- Move the annotated method to **another bean** and inject it.
- Inject `self` via `ApplicationContext.getBean(MyService.class)` and call `self.foo()`.

### Q46. What is optimistic locking?

Add `@Version` to an entity field. Hibernate then includes `WHERE id = ? AND version = ?` in UPDATEs and increments the version on each write.

If two threads read the same row, both try to update, the **second one gets 0 rows affected** → Hibernate throws `OptimisticLockException`. No lost update.

We map that to `409 Conflict` in `GlobalExceptionHandler`. See `entity/Product.version`.

### Q47. Optimistic vs Pessimistic locking — when do you use which?

- **Optimistic** — assume conflicts are rare; detect at commit time. No DB locks held. Scales well. On conflict, the client retries.
- **Pessimistic** (`SELECT ... FOR UPDATE`) — lock the row immediately. Use when conflicts are frequent and retrying is expensive.

This project uses **optimistic** for product stock (`@Version`).

### Q48. What is JPA auditing?

`@EnableJpaAuditing` + `AuditingEntityListener` + `@CreatedDate` / `@LastModifiedDate` on fields automatically fills in timestamps on INSERT / UPDATE. With an `AuditorAware` bean, you can also fill `@CreatedBy` / `@LastModifiedBy`.

See `entity/Auditable.java` (the `@MappedSuperclass` extended by all entities).

### Q49. What's the "Open-in-View" anti-pattern?

Spring Boot defaults to `spring.jpa.open-in-view=true` — the JPA session stays open during view rendering, so lazy loads "just work" even from a controller. **Sounds nice; is bad:**

- Hides the N+1 problem (lazy loads happen during JSON serialization).
- Holds a DB connection longer than necessary.
- Leaks lazy-loaded data into the web layer.

This project explicitly sets `open-in-view: false`. See `application.yml`.

### Q50. How does the JWT-secured request flow work end-to-end?

1. Client `POST /api/auth/login` with email + password.
2. `AuthService.login` calls `AuthenticationManager.authenticate(...)` — Spring's `DaoAuthenticationProvider` → `UserDetailsService` (JPA-backed) → `BCryptPasswordEncoder.matches`.
3. On success, `JwtEncoder` signs a JWT (HS256) with the user's email + roles.
4. Client sends `Authorization: Bearer <jwt>` on next calls.
5. The `oauth2ResourceServer` filter chain uses `JwtDecoder` to verify the signature and build a Spring `Authentication`, stored in `SecurityContext`.
6. `@PreAuthorize("hasRole('ADMIN')")` is then checked by a method-security proxy.

### Q51. Why is CSRF disabled in this app?

CSRF protection exists for **browser sessions that send cookies automatically** with every request. Because we're stateless and the JWT is sent explicitly via an `Authorization` header (not a cookie), there's no auto-attached credential — no CSRF risk.

If you ever store the JWT in a cookie, you must re-enable CSRF.

### Q52. Spring AOP vs AspectJ — what's the difference?

- **Spring AOP** — proxy-based. Only intercepts **public methods of Spring beans** when called from **outside the bean**. No build-time tooling. What this project uses.
- **AspectJ** — bytecode weaving (at compile time or load time). Can intercept any method, constructor, even field access. Needs a weaver/agent.

### Q53. JoinPoint / Pointcut / Advice — what's what?

- **JoinPoint** — a point in code where an aspect *could* run (e.g., a method call).
- **Pointcut** — an expression that picks **which** JoinPoints to actually advise.
- **Advice** — the code that runs at the matched JoinPoint. Five kinds: `@Before`, `@After`, `@AfterReturning`, `@AfterThrowing`, `@Around` (most powerful).

See `util/LoggingAspect.java` — uses `@Around` advice on a custom `@LogExecution` annotation pointcut.

### Q54. What is Micrometer?

A **vendor-neutral metrics facade** — think SLF4J, but for metrics. Your code uses `Counter`, `Gauge`, `Timer`. The `MeterRegistry` decides where they're exported (Prometheus, Datadog, CloudWatch, ...).

`service/OrderService` registers a `shop.orders.placed` counter that ticks on every successful order.

### Q55. How do you secure Actuator endpoints?

Same way as any other endpoint, via Spring Security URL rules:

```java
.requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
.requestMatchers("/actuator/**").hasRole("ADMIN")
```

See `config/SecurityConfig.java`.

### Q56. How do you write a custom `HealthIndicator`?

Implement `HealthIndicator`, return `Health.up()` / `Health.down()` with optional details. Spring auto-discovers it and exposes it under `/actuator/health` using the bean name minus the `HealthIndicator` suffix.

See `config/InventoryHealthIndicator.java` — exposes itself as `inventory` and marks DOWN if more than 50% of products are out of stock.

### Q57. Liveness vs Readiness probes — what's the difference?

- **Liveness** — *is the app still alive?* If DOWN, Kubernetes **restarts** the pod.
- **Readiness** — *is the app ready to receive traffic right now?* If DOWN, Kubernetes **stops routing** to it (but doesn't kill it). Used during startup, graceful shutdown, or while a downstream is unavailable.

Enable both via `management.endpoint.health.probes.enabled=true`.

### Q58. What's the testing pyramid for Spring apps?

- **Many unit tests** — no Spring context, just Mockito. Fast (millis). Example: `service/ProductServiceUnitTest`.
- **Some slice tests** — `@WebMvcTest`, `@DataJpaTest`. Load only the layer under test.
- **Few integration tests** — `@SpringBootTest`. Load the whole app. Slow but realistic.

The base of the pyramid is wide (lots of cheap tests), the top is narrow (few expensive ones).

### Q59. `@WebMvcTest` vs `@DataJpaTest`?

- **`@WebMvcTest(ProductController.class)`** — loads only MVC infra + the specified controller(s). Mock the service layer with `@MockBean`. Fast.
- **`@DataJpaTest`** — loads only JPA infra (no controllers, no security). Auto-configures in-memory H2 + `TestEntityManager`. Each test is automatically rolled back.

Both are *fast* and *focused*, unlike `@SpringBootTest` which boots everything.

### Q60. What is `@MockBean`?

It's a Spring-test-aware Mockito mock. It puts the mock **into the application context**, replacing any bean of that type.

Different from plain `@Mock`:
- `@Mock` — pure Mockito; not aware of Spring context.
- `@MockBean` — registered as a Spring bean so other beans get the mock when they `@Autowired` it.

See `controller/ProductControllerWebMvcTest`.

### Q61. How do you test Spring Security with MockMvc?

Add `spring-security-test` dependency. Then:

- `.with(jwt().jwt(j -> j.subject("alice")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN")))` — fake a JWT-authenticated user.
- `.with(user("alice").roles("USER"))` — for form/basic auth tests.
- `@WithMockUser` — class- or method-level shortcut.

See `controller/ProductControllerWebMvcTest`.

### Q62. What are Spring Events, and why use them?

A built-in **publish/subscribe** mechanism inside one Spring context. The publisher doesn't know who's listening:

```java
events.publishEvent(new OrderPlacedEvent(...));   // publisher
@EventListener
public void onOrderPlaced(OrderPlacedEvent e) { ... }   // subscriber
```

Why: **decoupling**. Adding email + SMS + audit listeners doesn't require changing `OrderService`.

This project publishes `OrderPlacedEvent` from `service/OrderService.placeOrder` and consumes it in `service/EmailService`.

### Q63. What does `@TransactionalEventListener(AFTER_COMMIT)` do?

A `@TransactionalEventListener` only fires when the publisher's transaction reaches a specific phase. Phases:

- `BEFORE_COMMIT` — before the transaction commits.
- `AFTER_COMMIT` — only if the transaction commits successfully.
- `AFTER_ROLLBACK` — only if it rolls back.
- `AFTER_COMPLETION` — either way.

`AFTER_COMMIT` is the magic that prevents "confirmation email sent for an order that was rolled back." See `service/EmailService.onOrderPlaced`.

### Q64. What's the catch with the default `@Async` executor?

By default, `@Async` uses `SimpleAsyncTaskExecutor`, which **creates a new thread per call** with no limits. Under load, your JVM runs out of threads and dies.

**Always provide a bounded `ThreadPoolTaskExecutor`** as a `@Bean`. See `config/AsyncConfig.applicationTaskExecutor` — capped at 8 threads with a queue.

### Q65. How does Resilience4j `@Retry` work?

You annotate a method with `@Retry(name = "exchangeRate", fallbackMethod = "fallback")`. Resilience4j wraps the call and:

1. If the method throws one of the configured `retry-exceptions`, retry up to `max-attempts` times with `wait-duration` between attempts.
2. If all attempts fail, the `fallbackMethod` is invoked (same signature + trailing `Throwable`).

Configuration lives in `application.yml` under `resilience4j.retry.instances.<name>`. See `service/ExchangeRateClient`.

### Q66. What other patterns does Resilience4j provide besides `@Retry`?

- **`@CircuitBreaker`** — after N failures, "open" the circuit and fail fast for a while; useful when a downstream is down.
- **`@RateLimiter`** — cap calls/sec to a method or downstream.
- **`@Bulkhead`** — limit concurrent calls (e.g., max 10 in flight).
- **`@TimeLimiter`** — cancel calls that take longer than N seconds.

You can stack these annotations (e.g. `@Retry` inside `@CircuitBreaker`).

---

## 🔴 ADVANCED — senior-leaning follow-ups

### Q67. Symmetric vs asymmetric JWT signing — when do you pick which?

- **HS256 (symmetric)** — one shared secret. Signer and verifier use the same key. Simple. Fine for monoliths or trusted internal services. Used by this app.
- **RS256 (asymmetric)** — private key signs, public key verifies. Lets you publish a JWKS so other services can verify **without** holding the signing secret. Use in microservices / multi-party systems.

### Q68. How do you "revoke" a JWT?

You don't, directly — JWTs are stateless bearer tokens. Workarounds:

1. **Short TTL + refresh tokens** — access tokens expire quickly; clients use a refresh token to get a new one. Revoke by refusing the refresh.
2. **Denylist** in Redis/DB — store revoked token IDs (`jti` claim); check on every request. Loses statelessness.
3. **Rotate signing keys** — invalidates *all* tokens at once. Nuclear option.

### Q69. JDK dynamic proxy vs CGLIB — when does Spring use which?

- **JDK dynamic proxy** — used when the bean implements at least one interface. Proxies the interface(s).
- **CGLIB** — used when there's no interface. Creates a subclass at runtime to override methods.

Implication: with CGLIB, the class **cannot be `final`**, and `private` / `final` methods can't be intercepted.

Since Spring Boot 2.5+, CGLIB is the default even when interfaces exist. Override with `spring.aop.proxy-target-class=false`.

### Q70. Why can't AOP intercept `private` methods or self-calls?

- **Private methods** aren't on the proxy interface or visible to the subclass — there's nothing for AOP to wrap.
- **Self-calls** (`this.foo()`) call the real object directly, bypassing the proxy entirely.

This is why `@Transactional`, `@Cacheable`, `@Async`, `@PreAuthorize` all share the same self-invocation pitfall.

Fixes:
- Make the method `public` and call it from **another bean**.
- Inject the bean into itself via `ApplicationContext`.
- Use AspectJ instead (bytecode weaving, no proxy).

### Q71. What is the thundering herd problem, and how does Spring Cache help?

A popular cache entry expires, and 1000 concurrent requests **all** try to recompute it simultaneously → DB gets hammered.

Spring Cache offers `@Cacheable(sync = true)` — only **one** request executes the method; the rest block until it finishes, then they all get the cached value.

Caveat: only works within a single JVM. For distributed caches you need locking at the cache provider level (Redis `SETNX`, etc.).

### Q72. Why are my Spring tests slow even though I have only a few `@SpringBootTest` classes?

Each **unique** test configuration creates a new `ApplicationContext` — which is expensive. The test framework caches contexts by a "signature" (annotations, properties, mock beans, etc.).

If you sprinkle `@TestPropertySource` or `@MockBean` differently across test classes, each variation forces a fresh context. Keep test configs identical across as many tests as possible to reuse the same cached context.

### Q73. Fat JAR vs Thin JAR vs Layered JAR?

- **Fat (uber) JAR** — all dependencies bundled inside one JAR. `java -jar app.jar` just works. Spring Boot's default.
- **Thin JAR** — dependencies live externally (Maven repo or `lib/`). Smaller upload, useful in cloud setups with shared libraries.
- **Layered JAR** (Spring Boot 2.3+) — the fat JAR is internally split into layers (`dependencies`, `spring-boot-loader`, `snapshot-dependencies`, `application`). In Docker, each layer = a Docker layer, so a code change only invalidates the small `application` layer, making rebuilds fast.

### Q74. How do you tune the JVM for running in containers?

- `-XX:MaxRAMPercentage=75` — limit heap to a fraction of the container's memory (instead of guessing physical RAM).
- `-XX:+UseContainerSupport` — already default on JDK 11+; respects cgroup limits.
- Use `tini` or `init: true` to reap zombie processes and forward signals.
- Always set a `HEALTHCHECK` in the Dockerfile or K8s probe.
- Handle `SIGTERM` cleanly → graceful shutdown (`server.shutdown=graceful`).

### Q75. What does graceful shutdown actually do?

When `server.shutdown=graceful` is set, on `SIGTERM`:

1. The embedded server **stops accepting new connections**.
2. In-flight requests are given up to `spring.lifecycle.timeout-per-shutdown-phase` to complete.
3. The JVM exits cleanly.

In Kubernetes: K8s sends `SIGTERM`, waits `terminationGracePeriodSeconds` for clean exit, then sends `SIGKILL`. Match these timeouts.

This project sets `server.shutdown: graceful` + 20s phase timeout in `application.yml`.

### Q76. In a multi-instance deployment, what's the problem with `@Scheduled`?

**Every instance fires the scheduled job.** If you have 3 pods and a "daily report" runs at 9am, the report runs 3 times.

Fixes:
- **ShedLock** — distributed lock backed by a DB or Redis row; only one pod can grab the lock per execution.
- **Quartz Scheduler** with JDBC store.
- Externalize the schedule (run as a separate CronJob in K8s).

### Q77. How does Spring's `ApplicationContext` differ from `BeanFactory`?

- **`BeanFactory`** — the basic IoC container: lazy bean creation, no extras.
- **`ApplicationContext`** extends `BeanFactory` and adds:
  - Eager singleton creation at startup.
  - Internationalization (`MessageSource`).
  - Event publication (`ApplicationEventPublisher`).
  - Environment abstraction (profiles, properties).
  - Bean post-processing for annotations.

You'll almost always use `ApplicationContext`. `BeanFactory` is mostly historical.

### Q78. What's a `BeanPostProcessor`?

A hook into the bean lifecycle — called **before and after** every bean's initialization. Spring uses them internally for many things (e.g., creating AOP proxies, processing `@Autowired`).

You can write your own to manipulate every bean as it's created (rare, but powerful — used by frameworks).

---

## How to use this Q&A

1. **Don't memorize.** Read a question, try to answer it in your own words, then check.
2. For every answer you couldn't explain confidently, **open the linked file** in this project and trace the real code.
3. Once a section feels solid, do the "break it on purpose" exercises from `README.md` — that's where the concepts really stick.
4. **Mock-interview yourself out loud**, ideally to a friend. Anything you stumble on becomes your next study target.
5. Track which difficulty tier you're confident with. Most 2-YOE interviews focus on 🟢 + 🟡 + half of 🟠; senior interviews lean on 🟠 + 🔴.

Good luck.
