# FoodApp Backend (Swiggy/Zomato-style) - modular monolith

Java 21 | Spring Boot 3.3 | MySQL 8 | Redis | JWT | Flyway | Maven multi-module

## Modules
| Module | What it does |
|---|---|
| `foodapp-common` | shared exceptions, error format |
| `foodapp-user` | OTP + JWT login, users, addresses, security, admin user management |
| `foodapp-restaurant` | restaurants, menus, owner & admin approval, nearby search |
| `foodapp-order` | cart (Redis), pricing, coupons, orders + state machine, payments, reviews, notifications, admin stats |
| `foodapp-delivery` | delivery partners, dispatch (Redis GEO), pickup/deliver, live tracking (poll + SSE) |
| `foodapp-app` | bootable app, config, Flyway migrations V1-V4 |

## Run
```bash
docker compose up -d redis        # MySQL = your own server; or: docker compose up -d  (also starts MySQL)
mvn clean install
mvn -pl foodapp-app spring-boot:run
```
Windows tip (set once, then open a NEW cmd window):
```
setx DB_USER root
setx DB_PASSWORD your_password
setx SERVER_PORT 8081
```
Flyway creates all tables on startup. Database `foodapp` must exist.

## Smoke test (Windows PowerShell)
```
powershell -ExecutionPolicy Bypass -File .\scripts\e2e-test.ps1 -Base http://localhost:8081
```
Runs the whole journey: login (4 roles) -> restaurant approval -> menu -> cart -> quote -> COD order -> accept ->
dispatch -> partner accept -> prepare/ready -> pickup -> tracking -> deliver -> review -> online payment + cancel/refund -> stats.

## Config (application.yml, all optional - defaults in code)
```yaml
app:
  pricing:   { tax-percent: 5, base-delivery-fee: 20, free-delivery-km: 2, per-km-fee: 8, free-delivery-above: 499, max-delivery-km: 10 }
  payment:   { provider: mock }          # mock | razorpay (then set RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET / RAZORPAY_WEBHOOK_SECRET)
  dispatch:  { offer-ttl-seconds: 30, search-radius-km: 5, min-payout: 25 }
  otp:       { dev-mode: true }          # false in production + plug an SMS provider in OtpService
```
Production: set `JWT_SECRET` (32+ chars), `OTP_DEV_MODE=false`.

## Roles
CUSTOMER, RESTAURANT (owner), PARTNER (rider), ADMIN (seeded phone 9999999999).

## API summary  (all under /api/v1)
**Auth/User**: POST auth/request-otp, auth/verify-otp, auth/refresh | GET/PUT users/me | CRUD users/me/addresses
**Browse (public)**: GET restaurants/nearby?lat&lng&radiusKm&cuisine&q&sort=distance|rating&page&size | GET restaurants/{id} | GET restaurants/{id}/reviews
**Owner**: restaurants (POST/GET/PUT, PATCH {id}/status), menu categories & items, PATCH items/{id}/availability |
  GET owner/orders[?status=..] | POST owner/orders/{id}/accept|reject|preparing|ready|cancel
**Cart (customer)**: GET cart | PUT cart/items?replace=false {itemId,quantity} | DELETE cart | GET cart/quote?addressId&couponCode
**Orders (customer)**: POST orders (header Idempotency-Key) {addressId,couponCode,paymentMethod ONLINE|COD} | GET orders | GET orders/{id} |
  POST orders/{id}/cancel | POST orders/{id}/review | GET orders/{id}/tracking | GET orders/{id}/track/stream (SSE)
**Payments**: POST payments/webhook (public, signature verified) | POST payments/mock/{orderId}/confirm?success=true (dev)
**Partner**: POST/GET partner/profile | PATCH partner/status {ONLINE|OFFLINE} | POST partner/location {lat,lng} (every ~5s) |
  GET partner/offers/current | POST partner/offers/{orderId}/accept|decline | GET partner/deliveries/current |
  POST partner/deliveries/{orderId}/pickup|deliver | GET partner/earnings
**Notifications (any role)**: GET notifications | GET notifications/unread-count | POST notifications/{id}/read | POST notifications/read-all
**Admin**: restaurants (GET ?status, POST {id}/approve|reject) | GET orders, POST orders/{id}/cancel | GET stats |
  coupons (POST, GET, PATCH {id}/active) | GET users, PATCH users/{id}/active | GET partners, GET deliveries

## Order state machine
```
CREATED -> PAYMENT_PENDING -> PLACED -> ACCEPTED -> PREPARING -> READY_FOR_PICKUP -> PICKED_UP -> DELIVERED
                 |               |         |            |              |
            PAYMENT_FAILED   CANCELLED / REJECTED   (cancel allowed by customer only until PLACED)
```
Every transition is checked in `OrderStateMachine` (who may do what), recorded in `order_status_history`,
and published as `OrderStatusChangedEvent` -> notifications, dispatch, live tracking.

## Design notes
- Prices are never trusted from the client: cart stores only item ids + quantities; totals are recomputed server-side at quote and checkout; `order_items` keeps name/price snapshots.
- Idempotency: `Idempotency-Key` header on order placement; payment confirmation handlers are idempotent.
- Coupons: atomic usage limit via a single `UPDATE ... WHERE used_count < usage_limit`; released on cancel/reject/payment failure.
- Concurrency: optimistic locking (`@Version`) on orders and deliveries.
- Dispatch: Redis GEO index of ONLINE partners (heartbeat TTL 90s); one offer at a time (30s TTL), next partner on decline/timeout (10s scheduler).
- Events are in-process Spring events (AFTER_COMMIT). To scale out, replace them with Kafka + a transactional outbox.
