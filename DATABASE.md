# Database Guide — Inspect Tables & Run Queries

How to manually browse and query the live database while the app is running. Covers **both** profiles:

- **dev profile** (default) → H2 in-memory, browser console — easy, no install
- **prod profile** → PostgreSQL in Docker — persistent, real-world

For an overview of *what* this project is, see [`README.md`](./README.md).
To get the app running first, see [`GETTING_STARTED.md`](./GETTING_STARTED.md).

---

## Contents

1. [Schema at a glance](#schema-at-a-glance)
2. [H2 Console (dev profile)](#h2-console-dev-profile) — easiest, browser-based
3. [PostgreSQL (prod profile)](#postgresql-prod-profile) — psql or GUI client
4. [Sample queries](#sample-queries) — copy-paste tour of the data
5. [FAQ / Common issues](#faq--common-issues)

---

## Schema at a glance

JPA creates four tables automatically from the entities under `src/main/java/.../entity/`. The schema is the same on H2 and Postgres — only the connection details differ.

| Table | What's in it | Key columns |
|---|---|---|
| `customers` | Seeded users + anyone who registered | `email`, `password_hash` (BCrypt), `role` (`USER` / `ADMIN`), `created_at`, `updated_at`, `version` |
| `products` | The 5 seeded items | `name`, `sku`, `price`, `stock`, `version` |
| `orders` | One row per placed order | `customer_id`, `status` (`PENDING` / `PAID` / `CANCELLED`), `total_amount`, `created_at`, `version` |
| `order_items` | Line items inside each order | `order_id`, `product_id`, `quantity`, `unit_price` |

Relationships:

```
customers (1) ────< orders (1) ────< order_items >──── (1) products
```

A `customer` has many `orders`; an `order` has many `order_items`; each `order_item` points to one `product`.

The `version` column on `customers`, `products`, and `orders` is the JPA **`@Version`** field that powers optimistic locking — Hibernate increments it on every update and refuses to save stale rows.

---

## H2 Console (dev profile)

The H2 web console ships built-in with Spring Boot — no installation, no driver download.

### Step 1 — Open the console

With the app running (`mvn spring-boot:run`), open in your browser:

**`http://localhost:8080/h2-console`**

### Step 2 — Fill the login form

Use **exactly** these values — they're the only ones that connect to the same in-memory DB the running app created:

| Field | Value |
|---|---|
| Saved Settings | `Generic H2 (Embedded)` *(prefilled)* |
| Driver Class | `org.h2.Driver` *(prefilled)* |
| **JDBC URL** | `jdbc:h2:mem:shop` |
| **User Name** | `sa` |
| **Password** | *(leave empty)* |

Click **Connect**.

> **"Database not found"?** The JDBC URL is wrong — must be exactly `jdbc:h2:mem:shop`. The `mem:` prefix and the name `shop` both matter: they tell H2 to attach to the running app's in-memory DB rather than create a new empty one.

### Step 3 — Browse the tables

The four tables appear in the left sidebar (see [Schema](#schema-at-a-glance) above). Click any table name → the SQL editor pre-fills `SELECT * FROM <table>`. Hit **Run** (or `Ctrl+Enter`).

### Step 4 — Run any SQL

Use the editor on the right. See [Sample queries](#sample-queries) below for a copy-paste tour.

### Important caveat — data is wiped on restart

H2 is **in-memory**. When you stop `mvn spring-boot:run`, **the entire database is wiped**. On the next start, `DataSeeder` re-creates the 2 customers and 5 products from scratch — but every order you placed and every user you registered is gone.

For data that survives restarts, switch to the [Postgres profile](#postgresql-prod-profile).

---

## PostgreSQL (prod profile)

If you're running `mvn spring-boot:run -Dspring-boot.run.profiles=prod` (Postgres in Docker), use one of these access methods.

### Option A — `psql` inside the Docker container *(no install needed)*

```bash
docker exec -it $(docker ps -qf "name=postgres") psql -U shop -d shop
```

Inside `psql`:

```sql
\dt                          -- list all tables
\d products                  -- describe the products table (columns + types + indexes)
\d+ orders                   -- same, with extra info (storage, comments)
SELECT * FROM products;      -- run any SQL
\q                           -- quit
```

Useful `psql` shortcuts:

| Command | What it does |
|---|---|
| `\dt` | list tables |
| `\d <table>` | describe a table |
| `\du` | list database users |
| `\l` | list databases |
| `\x` | toggle expanded display (great for wide rows) |
| `\timing` | show query execution time |

### Option B — A GUI client *(DBeaver, DataGrip, IntelliJ Database tool)*

Connection settings:

| Field | Value |
|---|---|
| Host | `localhost` |
| Port | `5432` |
| Database | `shop` |
| User | `shop` |
| Password | `shop` *(from `docker-compose.yml`)* |
| Driver | PostgreSQL |

### Persistence behaviour

Postgres data **persists** in the `pgdata` Docker volume — orders survive restarts. To wipe and start fresh:

```bash
docker compose down -v       # the -v also removes the volume
docker compose up -d         # fresh, empty DB
```

---

## Sample queries

The same SQL works on **both** H2 and Postgres — same schema, same column names. Paste any of these into the SQL editor.

### 1. Every product with its current stock, cheapest first

```sql
SELECT id, name, sku, price, stock
FROM products
ORDER BY price;
```

### 2. Who is registered (and proof passwords are hashed, never plain text)

```sql
SELECT id, email, name, role, created_at
FROM customers;
```

You should see `$2a$10$...` style BCrypt hashes — never the actual passwords.

### 3. Orders + the customer that placed them

```sql
SELECT o.id, c.email, o.status, o.total_amount, o.created_at
FROM orders o
JOIN customers c ON c.id = o.customer_id
ORDER BY o.created_at DESC;
```

### 4. Full order with line items (matches what `JOIN FETCH` does in `OrderRepository`)

```sql
SELECT oi.order_id,
       p.name AS product,
       oi.quantity,
       oi.unit_price,
       oi.quantity * oi.unit_price AS line_total
FROM order_items oi
JOIN products p ON p.id = oi.product_id
ORDER BY oi.order_id;
```

### 5. How many products are out of stock

```sql
SELECT COUNT(*) AS out_of_stock
FROM products
WHERE stock = 0;
```

This number should match the `outOfStock` value in `GET /actuator/health` → `inventory` component.

### 6. See optimistic locking in action — `version` increments on every update

```sql
SELECT id, name, stock, version
FROM products
WHERE id = 1;
```

Now place an order containing product 1 (via Postman or curl), then re-run this query — the `version` column has increased by 1. That's `@Version` doing its job.

### 7. Top-selling products (analytical example)

```sql
SELECT p.name,
       SUM(oi.quantity) AS total_sold,
       SUM(oi.quantity * oi.unit_price) AS total_revenue
FROM order_items oi
JOIN products p ON p.id = oi.product_id
GROUP BY p.name
ORDER BY total_sold DESC;
```

### 8. Schema introspection

**On H2:**

```sql
SHOW TABLES;
SHOW COLUMNS FROM products;
```

**On Postgres:**

```sql
\dt
\d products
```

Or via standard SQL (works on both):

```sql
SELECT table_name FROM information_schema.tables
WHERE table_schema = 'PUBLIC' OR table_schema = 'public';

SELECT column_name, data_type, is_nullable
FROM information_schema.columns
WHERE table_name = 'products';
```

---

## FAQ / Common issues

| Question / Symptom | Answer |
|---|---|
| **"Database not found"** in H2 console | JDBC URL wrong. Must be `jdbc:h2:mem:shop` — the `mem:` prefix matters. |
| **H2 console URL gives 404** | The `dev` profile isn't active, or `spring.h2.console.enabled` is false. Check `application.yml`. |
| **H2 console loads but is blank** | The X-Frame-Options header is blocking the iframe. `SecurityConfig` already sets `frameOptions(sameOrigin)` to fix this — make sure that line is intact. |
| **All my orders disappeared after restart** | Expected — H2 is in-memory. Use the Postgres profile for persistence. |
| **`docker exec` says "no such container"** | The Postgres container isn't running. Start it with `docker compose up -d`. |
| **psql says "password authentication failed"** | The container's `POSTGRES_PASSWORD` doesn't match what you typed. Check `docker-compose.yml`. |
| **I want to reset the seed data** | H2: just restart the app. Postgres: `docker compose down -v && docker compose up -d`, then restart the app. |
| **Can I edit data directly in the console?** | Yes — `UPDATE` and `DELETE` work. But beware: skipping the API skips business rules, validation, events, audit columns and `version` checks. |
