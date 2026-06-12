# Getting Started — Run & Verify

A complete walkthrough from a fresh clone to a verified, running app. Each step shows the **command** and what successful **output** looks like, so you know whether it worked.

For an overview of *what* this project is, see [`README.md`](./README.md).
For interview-prep Q&A on every Spring Boot concept used here, see [`INTERVIEW_QA.md`](./INTERVIEW_QA.md).

---

## Contents

1. [Prerequisites](#prerequisites)
2. [Step-by-step walkthrough](#step-by-step-walkthrough) (13 steps)
3. [Test the API in Postman](#test-the-api-in-postman) — easier than curl
4. [Inspect the database manually](#inspect-the-database-manually) — pointer to [`DATABASE.md`](./DATABASE.md)
5. [Run with Postgres (production-like profile)](#run-with-postgres-production-like-profile)
6. [Troubleshooting](#troubleshooting)

---

## Prerequisites

| Tool | Version | Required for |
|---|---|---|
| Java | 17 or newer | building and running the app |
| Maven | 3.6 or newer | building |
| Docker | any recent | optional — only for the Postgres profile |
| `curl` | any | running the verification commands below |

Quickly check what you have:

```bash
java -version
mvn -version
```

> On Windows, the commands below assume Git Bash or WSL. PowerShell users either install Git Bash, or escape inner quotes in the JSON payloads.

---

## Step-by-step walkthrough

### Step 1 — Build the project

```bash
mvn clean install -DskipTests
```

**Expected** — ends with `BUILD SUCCESS`. First build downloads dependencies (~2–5 min); later builds are quick.

### Step 2 — Run the full test suite

```bash
mvn test
```

**Expected** — near the end:

```
Tests run: 20, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

In the test logs you'll also see proof that the async event wiring works:

```
[shop-async-1] [email-mock] Sending order confirmation for order #1 ...
```

That `[shop-async-1]` thread is the custom executor — it ran on a background thread, after the order's transaction committed. For failed (rolled-back) orders, no email log appears — proving the `AFTER_COMMIT` phase correctly skipped work that was rolled back.

### Step 3 — Start the app

```bash
mvn spring-boot:run
```

**Expected** — after ~10 seconds you should see:

```
Tomcat started on port 8080 (http)
Started ShopApplication in X.XX seconds
```

The app is now serving requests at `http://localhost:8080`. **Leave this terminal running** — open a new one for the next steps.

### Step 4 — Verify the app is alive

**Easiest:** open [`http://localhost:8080`](http://localhost:8080) in your browser. You should see a green **"Server is up"** landing page with links to the main endpoints and the demo credentials.

**Or via terminal:**

```bash
curl http://localhost:8080/actuator/health
```

**Expected**:

```json
{"status":"UP","components":{...,"inventory":{"status":"UP","details":{"totalProducts":5,"outOfStock":1}}}}
```

The `inventory` block confirms the custom `HealthIndicator` is registered and working.

### Step 5 — Verify the demo data was seeded

```bash
curl http://localhost:8080/api/products
```

**Expected** — a paginated JSON response containing 5 products: Wireless Mouse, Mechanical Keyboard, 27" Monitor, USB-C Cable, Coffee Mug.

### Step 6 — Log in as Alice

```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"alice@shop.local","password":"alice123"}'
```

**Expected**:

```json
{"accessToken":"eyJhbGciOi...","expiresInSeconds":3600,"role":"USER"}
```

**Copy the `accessToken` value** — you'll paste it in place of `<TOKEN>` for the next steps. The token is valid for 1 hour.

### Step 7 — Place an order

```bash
curl -X POST http://localhost:8080/api/orders \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"lines":[{"productId":1,"quantity":2}]}'
```

**Expected** — HTTP 201 Created, with the new order in the body (status `PENDING`, totalAmount `50.00`).

### Step 8 — Verify the async email-mock fired

Look back at the **app's terminal** (the one running `mvn spring-boot:run`). You should see two new lines:

```
[shop-async-1] [email-mock] Sending order confirmation for order #1 to alice@shop.local ...
[shop-async-1] [email-mock] Confirmation for order #1 delivered (thread: shop-async-1)
```

The `[shop-async-1]` thread name proves the email ran on the custom thread pool — **not** on the HTTP request thread.

### Step 9 — View Alice's orders

```bash
curl -H "Authorization: Bearer <TOKEN>" http://localhost:8080/api/orders/me
```

**Expected** — a page containing the order you just placed.

### Step 10 — Verify role-based access (the "blocked" path)

```bash
curl -X POST http://localhost:8080/api/products \
  -H "Authorization: Bearer <TOKEN>" \
  -H "Content-Type: application/json" \
  -d '{"name":"Test","sku":"T-1","price":1,"stock":1}'
```

**Expected** — HTTP 403 Forbidden. Alice has the `USER` role; only `ADMIN` can create products. This proves `@PreAuthorize` is enforcing access.

### Step 11 — Verify the external API call + Resilience4j retry

```bash
curl http://localhost:8080/api/products/1/price-in-inr
```

**Expected** — `{"productId":1,"currency":"INR","amount":2087.50}` (the actual amount depends on the current USD→INR rate from the Frankfurter API).

If you turn off your internet and try again, after ~1.5 seconds (3 retries × 500ms backoff) the fallback kicks in and you get an approximate amount based on the hard-coded rate of 83.50.

### Step 12 — Browse the database (optional)

In your browser, open `http://localhost:8080/h2-console` and connect with:

- JDBC URL: `jdbc:h2:mem:shop`
- User: `sa`
- Password: (empty)

You can run SQL against the live tables (`customers`, `products`, `orders`, `order_items`).

> For the full schema tour, copy-paste sample queries, and the Postgres alternative, see [**DATABASE.md**](./DATABASE.md).

### Step 13 — Stop the app

In the app's terminal, press `Ctrl+C`. **Expected** — you'll see a graceful-shutdown log:

```
Commencing graceful shutdown. Waiting for active requests to complete
```

This proves `server.shutdown=graceful` is working.

---

## Test the API in Postman

A ready-made Postman collection + environment ships with the project under [`postman/`](./postman/):

- [`spring-shop.postman_collection.json`](./postman/spring-shop.postman_collection.json) — 21 requests across 6 folders
- [`spring-shop.local.postman_environment.json`](./postman/spring-shop.local.postman_environment.json) — environment with `baseUrl` pre-set to `http://localhost:8080`

### Import both

1. Open Postman.
2. Click **Import** → **Files** → select **both files at once** (collection + environment).
3. In the top-right environment dropdown, pick **spring-shop (local)**.
4. You'll see the **spring-shop** collection in the sidebar with 6 folders and 21 requests.

> **Why import the environment?** Postman has a long-standing quirk where, after importing a collection, the variables show an "Initial value" but an empty "Current value" — and Postman uses the Current value at runtime. The environment file sets both correctly, so `{{baseUrl}}` resolves to `http://localhost:8080` immediately. If you skip the environment file, see [Fix: `{{baseUrl}}` not resolving](#fix-baseurl-not-resolving) below.

### Run it in order

The collection uses **collection variables** that are auto-populated by login requests, so you just run them in order:

| # | Folder / Request | What it does |
|---|---|---|
| 1 | **01 - Auth** → `Login - Alice (USER)` | Logs in and saves the JWT into `{{userToken}}` |
| 2 | **01 - Auth** → `Login - Admin` | Logs in and saves the admin JWT into `{{adminToken}}` |
| 3 | **02 - Products (public)** → any | Lists / fetches products — no auth required |
| 4 | **03 - Products (admin only)** → `Create product` | Uses `{{adminToken}}` automatically; returns 201 + Location |
| 5 | **04 - Orders** → `Place an order` | Uses `{{userToken}}`; saves the new id into `{{orderId}}` |
| 6 | **04 - Orders** → `My orders` / `Cancel order` | Use the auto-saved `{{orderId}}` |
| 7 | **05 - Actuator** → `Health` / `Metrics` | Health is public; metrics needs the admin token |
| 8 | **06 - Negative tests** | Demonstrates 401 (wrong password), 403 (USER tries admin op), 400 (validation), 401 (no token) |

Each request includes built-in **test assertions** (status code, response shape, role, etc.), so you'll see green/red ticks in Postman's "Test Results" tab without writing anything yourself.

### Variables you can edit

| Variable | Default | Purpose |
|---|---|---|
| `baseUrl` | `http://localhost:8080` | Change if running on a different host/port |
| `productId` | `1` | Default product targeted by single-product requests |
| `userToken`, `adminToken`, `orderId`, `createdProductId` | *(auto)* | Set by the login / create requests — don't edit by hand |

### Run the whole collection in one click

In Postman, right-click the **spring-shop** collection → **Run collection** → click **Run spring-shop**. All 21 requests execute in sequence and you get a pass/fail report — a great way to confirm a fresh build works end-to-end.

### Fix: `{{baseUrl}}` not resolving

If your requests fail with `Invalid URL` or you see the URL bar showing `{{baseUrl}}/api/...` in orange (unresolved), one of these will fix it:

| Option | How |
|---|---|
| **Recommended** | Import the **environment file** too (`spring-shop.local.postman_environment.json`) and select it in the top-right dropdown |
| Manual fix on collection | Click the **spring-shop** collection → **Variables** tab → copy each row's "Initial value" into "Current value" (or use the **Persist all** button) → Save |
| Manual fix per request | In the URL bar, replace `{{baseUrl}}` with `http://localhost:8080` (not recommended — loses portability) |

You can verify a variable is resolved by hovering over `{{baseUrl}}` in the URL bar — Postman shows a tooltip with the resolved value.

---

## Inspect the database manually

Want to browse tables, run SQL, or verify what your API actually wrote? See [**DATABASE.md**](./DATABASE.md) — a complete guide covering:

- **H2 console** (dev profile) — open `http://localhost:8080/h2-console`, no install needed
- **PostgreSQL** (prod profile) — `psql` via Docker, or a GUI client like DBeaver/DataGrip
- **Schema** — the 4 tables (`customers`, `products`, `orders`, `order_items`) and how they relate
- **8 sample queries** — copy-paste tour of the data, including a check that proves optimistic locking is wired
- **FAQ** — common issues like *"Database not found"*, blank console, password failures

---

## Run with Postgres (production-like profile)

Instead of the in-memory H2, you can run against real PostgreSQL:

```bash
docker compose up -d                                  # start Postgres on :5432
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

Differences in the `prod` profile:

- Real Postgres — data **persists** across restarts (volume `pgdata`).
- Demo data seeding is **off** (`seed-data: false`).
- Hibernate **validates** the schema rather than creating it (`ddl-auto: validate`).
- H2 console is disabled.

---

## Troubleshooting

| Symptom | Likely cause | Fix |
|---|---|---|
| `Port 8080 already in use` | Another app is on port 8080 | Stop the other app, or run with `mvn spring-boot:run -Dspring-boot.run.arguments=--server.port=9090` |
| `java: command not found` | JDK not installed or not on PATH | Install JDK 17+ and add `JAVA_HOME/bin` to PATH |
| `mvn: command not found` | Maven not installed or not on PATH | Install Maven 3.6+ |
| Build hangs while downloading | Slow network on first run | Wait — first build pulls ~150 MB of dependencies into `~/.m2` |
| `401 Unauthorized` on `/api/orders` | Missing / expired JWT | Re-run Step 6 to get a fresh token (1h TTL) |
| `400 Bad Request` with `errors` map | Validation failed | Check the `errors` field in the response for the offending field |
| `price-in-inr` returns the 83.50 fallback every time | No internet, or Frankfurter API is blocked | This is *expected* fallback behavior — proves Resilience4j retry + fallback works |
| `curl` quoting errors on Windows PowerShell | PowerShell parses quotes differently | Use Git Bash, WSL, or escape inner double-quotes: `-d '{\"email\":...}'` |
| Tests fail with port-in-use | Leftover instance from a crashed run | Find the Java process and kill it (`jps` / Task Manager) |
