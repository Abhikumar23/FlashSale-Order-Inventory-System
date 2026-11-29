# FlashSale – High-Concurrency Order & Inventory System

A backend for a **flash sale**: 100 smartphones, 1,000 customers clicking "Buy" at the same second.
The system guarantees that **exactly 100 units are sold – never 101** – even with retries, payment failures,
duplicate Kafka messages and service restarts.

Built with **Java 17, Spring Boot 3, MySQL, MongoDB, Redis, Kafka, Spring AI (ChatClient), Docker** as three
independent microservices in one Maven monorepo.

---

## What it guarantees

| Requirement | How it is solved |
|---|---|
| Never sell more than the stock | One atomic SQL update: `UPDATE products SET available_stock = available_stock - ? WHERE id = ? AND available_stock >= ?` |
| A retried request must not create two orders | `Idempotency-Key` header + `UNIQUE(user_id, idempotency_key)` in MySQL |
| Payment failure gives the stock back | Order Service consumes `payment.result`, cancels the order and releases the reservation in one transaction |
| A Kafka message delivered twice has no double effect | Idempotent consumers (`processed_events` table, unique `payment` per order, unique `eventId` in MongoDB) |
| Events are never lost between DB and Kafka | **Outbox pattern** – the event is saved in the same MySQL transaction as the order |
| Unpaid orders do not block stock forever | Reservation deadline + expiry job releases stock |
| A late payment cannot confirm a cancelled order | Order row is locked, status is checked, late payment is flagged `REFUND_REQUIRED` |
| Users can check order & payment status | `GET /api/orders/{orderNumber}` (+ `/history`), `GET /api/payments/order/{orderNumber}` |
| Correct under concurrency | Integration test with **1000 parallel buyers** against real MySQL (Testcontainers) + k6 load test |

> **MySQL is the single source of truth for stock and orders.** Redis is only used for caching product details and
> rate limiting. If Redis dies, the shop keeps working and stock is still correct.

---

## Architecture

```
                         ┌─────────────────────────────────────────────┐
   Client / k6 / React   │              ORDER SERVICE  :8081           │
   ────────────────────► │  Spring Security (JWT) · Products · Orders  │
   REST + JWT            │  Inventory · Idempotency · Rate limit       │
                         │  Outbox publisher · Expiry job · Reconcile  │
                         └───────┬───────────────┬──────────────┬──────┘
                                 │               │              │
                          ┌──────▼─────┐   ┌─────▼─────┐  ┌─────▼──────┐
                          │   MySQL    │   │   Redis   │  │   Kafka    │
                          │ order_db   │   │ cache +   │  │            │
                          │ (truth)    │   │ rate limit│  │            │
                          └────────────┘   └───────────┘  └──┬───┬───┬─┘
                                                             │   │   │
              payment.requested ────────────────────────────►│   │   │
              order.created / order.cancelled ───────────────┼───┼──►│
                                                             │   │   │
        ┌────────────────────────────────────────────────────▼┐  │  ┌▼────────────────────────────┐
        │ PAYMENT SERVICE :8082                                │  │  │ NOTIFICATION SERVICE :8083  │
        │ simulated gateway, MySQL payment_db                  │  │  │ MongoDB · Spring AI         │
        │ one payment per order (unique)                       │  │  │ ChatClient · retry job      │
        └───────────────────────┬──────────────────────────────┘  │  └─────────────────────────────┘
                                │  payment.result ────────────────┘ (consumed by Order + Notification)
                                └──► Order Service
```

### Kafka topics

| Topic | Producer | Consumers |
|---|---|---|
| `payment.requested` | Order Service (via outbox) | Payment Service |
| `payment.result` | Payment Service | Order Service, Notification Service |
| `order.created` | Order Service (via outbox) | Notification Service |
| `order.cancelled` | Order Service (via outbox) | Notification Service |
| `*.DLT` | Spring Kafka error handler | (inspect with Kafka UI) |

### Order lifecycle

```
            place order (stock reserved)
                      │
                      ▼
              PENDING_PAYMENT ──── payment SUCCESS ───► CONFIRMED   (stock sold)
                      │
                      ├──────────── payment FAILED ───► CANCELLED   (stock released)
                      │
                      └── not paid before deadline ───► EXPIRED     (stock released)
                                                          │
                          late SUCCESS payment arrives ───┘ paymentStatus = REFUND_REQUIRED (order stays EXPIRED)
```

---

## Project structure

```
flashsale/
├── pom.xml                      parent POM (Maven monorepo)
├── common-events/               Kafka event classes + topic names shared by all services
├── order-service/               :8081  products, inventory, orders, security, cache, outbox, jobs
│   └── src/main/java/com/flashsale/order/
│       ├── config/  security/  product/  inventory/  order/  messaging/  cache/  common/
├── frontend/                    React + Vite + Tailwind + Axios UI (http://localhost:5173)
├── payment-service/             :8082  consumer, service, entity, publisher
├── notification-service/        :8083  consumer, service, retry, MongoDB
├── load-tests/flashsale.js      k6 script
├── docker/mysql-init/init.sql   creates order_db and payment_db
├── docker-compose.yml           MySQL, MongoDB, Redis, Kafka, Kafka UI + the 3 services
├── docs/INTERVIEW_GUIDE.md      how to explain the backend in an interview
├── docs/FRONTEND_CONCEPTS.md    React / Axios / JWT / proxy concepts explained simply
└── .env.example
```

Each service has its own `Dockerfile` (multi-stage: Maven build → small JRE image, non-root user, health check).

---

## Run it

### Option A – everything in Docker (easiest)

```bash
cp .env.example .env          # optional, defaults work
docker compose up --build
```

| What | URL |
|---|---|
| **Frontend (shop + admin)** | http://localhost:5173 |
| Order Service Swagger UI | http://localhost:8081/swagger-ui.html |
| Payment Service Swagger UI | http://localhost:8082/swagger-ui.html |
| Notification Service Swagger UI | http://localhost:8083/swagger-ui.html |
| Kafka UI (topics, messages, DLT) | http://localhost:8090 |
| Health / metrics | `http://localhost:808x/actuator/health`, `/actuator/prometheus` |

On first start an **admin** user (`admin` / `Admin@123`) and 4 demo products (ongoing, upcoming, expired) are created.

### Option B – infrastructure in Docker, services from your IDE

```bash
docker compose up -d mysql mongo redis kafka
mvn clean install -DskipTests            # builds common-events and all services
cd order-service        && mvn spring-boot:run     # terminal 1
cd payment-service      && mvn spring-boot:run     # terminal 2
cd notification-service && mvn spring-boot:run     # terminal 3
```
(Requires Java 17+ and Maven 3.9+. Defaults connect to `localhost`, Kafka on `localhost:29092`.)

### Optional: AI-written notifications (Spring AI)

```bash
AI_ENABLED=true OPENAI_API_KEY=sk-... docker compose up --build
```
With `AI_ENABLED=false` (default) notifications use simple templates. If the AI call fails, the template is used,
so a notification is never lost because of the LLM.

---

## Try it (curl)

```bash
# 1. register a customer (returns a JWT)
curl -s -X POST localhost:8081/api/auth/register -H 'Content-Type: application/json' \
  -d '{"username":"abhi","password":"secret123"}'

TOKEN=<paste token here>

# 2. see products that are on sale right now
curl -s 'localhost:8081/api/products?status=ONGOING'

# 3. buy (the Idempotency-Key must be new for each purchase attempt)
curl -s -X POST localhost:8081/api/orders \
  -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
  -H "Idempotency-Key: $(uuidgen)" \
  -d '{"productId":1,"quantity":1}'

# 4. check order + payment status (a second later it is CONFIRMED or CANCELLED)
curl -s localhost:8081/api/orders/FS-XXXXXXXXXXXX -H "Authorization: Bearer $TOKEN"
curl -s localhost:8081/api/orders/FS-XXXXXXXXXXXX/history -H "Authorization: Bearer $TOKEN"
curl -s localhost:8082/api/payments/order/FS-XXXXXXXXXXXX
curl -s localhost:8083/api/notifications/order/FS-XXXXXXXXXXXX
```

### API summary

| Method | Path | Who | Purpose |
|---|---|---|---|
| POST | `/api/auth/register`, `/api/auth/login` | public | get JWT |
| GET | `/api/products?status=&search=&page=&size=` | public | list (UPCOMING / ONGOING / EXPIRED) |
| GET | `/api/products/{id}` | public | detail (Redis cached, 15s TTL) |
| POST / PUT / DELETE | `/api/products[/{id}]` | ADMIN | manage products |
| POST | `/api/orders` | USER | place order (`Idempotency-Key` header required) |
| GET | `/api/orders`, `/api/orders/{no}`, `/api/orders/{no}/history` | USER | my orders, status, audit trail |
| GET | `/api/admin/orders?status=` | ADMIN | all orders |
| GET | `/api/admin/inventory/{productId}/reconcile` | ADMIN | proves `total = available + reserved + sold` |

Errors always look like `{ "timestamp", "status", "code", "message", "path" }`. Codes include `OUT_OF_STOCK`,
`SALE_NOT_STARTED`, `SALE_ENDED`, `PURCHASE_LIMIT_EXCEEDED`, `IDEMPOTENCY_KEY_REUSED`, `RATE_LIMITED`.

---

## Tests

```bash
mvn test        # Docker must be running (Testcontainers starts MySQL)
```

| Test | Proves |
|---|---|
| `thousandBuyersForHundredPhones_neverOversells` | 1000 parallel buyers → exactly 100 orders, 900 `OUT_OF_STOCK`, stock = 0 |
| `sameIdempotencyKeySentConcurrently_createsOnlyOneOrder` | 10 parallel retries → 1 order, stock reduced once |
| `paymentFailure_releasesStockOnlyOnce` | failure restores stock; duplicate event does not restore twice |
| `paymentSuccess_confirmsOrder` | reserved → sold |
| `expiredOrder_releasesStock_andLatePaymentIsNotConfirmed` | expiry works; late payment → `REFUND_REQUIRED` |
| `purchaseLimit_isEnforced` | per-user limit |
| `PaymentServiceTest` (Mockito) | success / failure / duplicate request |

### Load test (k6)

```bash
k6 run load-tests/flashsale.js
```
It creates a product with 100 units, registers 1000 users, fires 1000 purchases at once, retries every successful one with
the same key, then prints the inventory reconciliation report. The threshold `orders_created == 100` fails the run if
even one extra unit is sold.

---

## Important design decisions (and why)

1. **Atomic conditional UPDATE instead of read-then-write.** "Read stock, check, write stock" lets two requests read `1`
   at the same time and both succeed. A single `UPDATE ... WHERE available_stock >= qty` is checked and applied by MySQL
   under a row lock, so it is impossible to go below zero.
2. **Everything about one purchase is one transaction.** Reserve stock + order + reservation + history + outbox rows
   commit together or roll back together.
3. **Outbox pattern.** Sending to Kafka inside the transaction can fail halfway (order saved, event lost). Saving the
   event in MySQL with the order and publishing it afterwards gives *at-least-once* delivery.
4. **Idempotent consumers.** At-least-once means duplicates happen, so every consumer is safe to run twice.
5. **Single place for status changes (`OrderStateService`) + row lock on the order.** The payment consumer and the expiry
   job can never change the same order at the same time.
6. **Per-user row lock when ordering.** Two simultaneous requests of the same user run one after another, so the purchase
   limit and idempotency check cannot be bypassed. Different users never block each other.
7. **Redis is optional.** Cached stock is for display only; the real check is always in MySQL. If Redis is down, caching
   and rate limiting are skipped (fail-open).
8. **Soft delete for products**, so old orders keep a valid reference.
9. **Dead-letter topics.** A message that fails 3 retries is parked in `<topic>.DLT` instead of blocking the partition.

## Known limitations (honest list)

* `ddl-auto=update` is used for simplicity – a production system would use Flyway migrations.
* The outbox publisher is a polling job; with several Order Service instances, rows should be claimed with
  `SELECT ... FOR UPDATE SKIP LOCKED` (or use Debezium CDC). Duplicates would still be harmless because of idempotent consumers.
* All buyers update one product row, so that row is the throughput limit (typically a few thousand orders/second on one
  MySQL). Sharding stock into buckets or a Redis pre-reservation would scale further – the design allows it.
* Late successful payments are flagged `REFUND_REQUIRED`; the automatic refund call is not implemented.
* Payment and notification APIs are unauthenticated; in production they sit behind an API gateway.
* Fixed-window rate limiting can allow a short burst at window edges.

## Frontend
`frontend/` is a React (JavaScript) + Vite + Tailwind + Axios app: shop, product detail with Buy, live order tracking
(payment + history + notifications), and an admin Flash Sale table. See [`frontend/README.md`](frontend/README.md).

## Ideas for next steps
API gateway, Flyway, Redis stock pre-reservation, refund flow, Debezium outbox.

---

## Resume bullets (copy and adapt)

* Built **FlashSale**, a 3-service Spring Boot microservice system (Order, Payment, Notification) that sells limited stock
  under heavy concurrency; verified **0 oversells with 1,000 parallel buyers for 100 units** using JUnit + Testcontainers and k6.
* Implemented **atomic inventory reservation** (conditional SQL update), **idempotency keys**, and per-user locking in MySQL/JPA.
* Designed **reliable event flow** with the **Outbox pattern**, Kafka **idempotent consumers**, retries and **dead-letter topics**.
* Added **reservation expiry & reconciliation jobs**, an order status audit trail, and protection against late payments.
* Used **Redis** for product caching and rate limiting, **MongoDB** for notification history, **Spring AI ChatClient** for
  generated messages with template fallback, JWT security with roles, and **Docker Compose** for one-command deployment.
