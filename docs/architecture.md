# Architecture

## High-Level View

```
                         ┌──────────────────┐
   Customer ── REST ────▶│  Order Service   │──▶ order_db (MySQL)
                         │  (port 8081)     │
                         └───────┬──────────┘
                                 │ publish OrderCreated
                                 ▼
                         ┌──────────────────┐
                         │  topic: order-events
                         └───────┬──────────┘
                                 │ consume
                                 ▼
                         ┌──────────────────┐
   Admin ── REST ───────▶│ Inventory Service │──▶ inventory_db (MySQL)
                         │  (port 8082)     │
                         └───────┬──────────┘
                                 │ publish OrderConfirmed / OrderRejected
                                 ▼
                         ┌──────────────────┐
                         │ topic: inventory-events
                         └───────┬──────────┘
                                 │ consume
                                 ▼
                         Order Service updates status
```

## Services

### Order Service (port 8081)
- `POST /api/orders` — create an order (status starts as PENDING), publish OrderCreated
- `GET /api/orders` — list all orders
- `GET /api/orders/{id}` — fetch one order
- Consumes inventory-events and sets CONFIRMED / REJECTED

### Inventory Service (port 8082)
- `POST /api/products` — create a product
- `GET /api/products` — list products
- `GET /api/products/{id}` — fetch one product
- `PUT /api/products/{id}` — update product details
- `GET /api/products/{id}/stock` — check available quantity
- Consumes order-events, reserves stock, publishes the result

## Key Decisions

1. **Database per service.** `order_db` and `inventory_db` are fully separate. The
   `product_id` in `order_items` is a logical reference only — no cross-database
   foreign key, because that would couple the services.

2. **Asynchronous processing.** `POST /api/orders` returns immediately with a PENDING
   order. Stock checking happens in the background via Kafka, so the API response time
   does not depend on the Inventory Service.

3. **Idempotent consumption.** Kafka can redeliver events (at-least-once semantics).
   The Inventory Service guards against double stock deduction by tracking processed
   order IDs, and the Order Service ignores result events for orders that are no longer
   PENDING.

4. **Transactional stock updates.** Stock checks and deductions happen inside a single
   database transaction (`SELECT ... FOR UPDATE`) so two concurrent orders cannot
   oversell the same product.

## Failure Handling

| Failure | Behavior |
|---|---|
| Inventory Service down | Order events remain in Kafka; processed on restart |
| Stock insufficient | OrderRejected event; order status becomes REJECTED |
| Unknown product in order | OrderRejected event with a reason |
| Duplicate event delivered | Idempotency checks prevent double deduction / double status change |
