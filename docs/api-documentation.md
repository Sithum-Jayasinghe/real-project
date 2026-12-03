# API Documentation

Both services expose interactive Swagger UI once running.

| Service | Swagger UI | OpenAPI JSON |
|---|---|---|
| Order Service | http://localhost:8081/swagger-ui/index.html | http://localhost:8081/v3/api-docs |
| Inventory Service | http://localhost:8082/swagger-ui/index.html | http://localhost:8082/v3/api-docs |

---

## Order Service — `localhost:8081`

### POST /api/orders
Create a new order. Order is saved as `PENDING` and an `OrderCreated` event is published to Kafka. The status updates asynchronously to `CONFIRMED` or `REJECTED`.

**Request body**
```json
{
  "customerName": "Sithum Jayasinghe",
  "customerEmail": "sithum@example.com",
  "items": [
    { "productId": 2, "quantity": 2, "unitPrice": 25.50 },
    { "productId": 3, "quantity": 1, "unitPrice": 45.00 }
  ]
}
```

**Responses**
| Code | Meaning |
|---|---|
| 201 | Order created (status: PENDING) |
| 400 | Validation failed (e.g. invalid email, empty items, negative price) |

---

### GET /api/orders
Returns all orders sorted newest-first.

**Response** `200 OK` — array of order objects.

---

### GET /api/orders/{id}
Returns one order by ID. Poll this after placing an order to see PENDING → CONFIRMED / REJECTED.

**Responses**
| Code | Meaning |
|---|---|
| 200 | Order found |
| 404 | Order not found |

---

## Inventory Service — `localhost:8082`

### POST /api/products
Create a new product.

**Request body**
```json
{
  "productName": "Webcam 1080p",
  "description": "Full HD USB webcam",
  "price": 35.00,
  "availableQuantity": 25
}
```

**Responses**
| Code | Meaning |
|---|---|
| 201 | Product created |
| 400 | Validation failed |
| 409 | Product name already exists |

---

### GET /api/products
Returns all products sorted alphabetically.

---

### GET /api/products/{id}
Returns one product. `404` if not found.

---

### PUT /api/products/{id}
Update all fields of an existing product.

**Request body** — same schema as POST.

**Responses** `200` updated, `404` not found, `409` name collision.

---

### GET /api/products/{id}/stock
Lightweight stock check.

**Response**
```json
{
  "productId": 2,
  "productName": "Wireless Mouse",
  "availableQuantity": 95,
  "inStock": true
}
```

---

## Order Status Flow

```
POST /api/orders
       │
       ▼
  status: PENDING  (immediate response)
       │
       │  Kafka: order-events
       ▼
  Inventory Service checks stock
       │
       ├─ stock OK  → publishes OrderConfirmed → status: CONFIRMED
       └─ stock low → publishes OrderRejected  → status: REJECTED
```

## Validation Rules

| Field | Rule |
|---|---|
| customerName | Required, max 100 chars |
| customerEmail | Required, valid email format, max 150 chars |
| items | At least one item required |
| productId | Positive integer |
| quantity | Minimum 1 |
| unitPrice | Cannot be negative |
| price (product) | Cannot be negative |
| availableQuantity | Cannot be negative |

## Error Response Format
All errors return a consistent JSON body:
```json
{
  "timestamp": "2026-12-03T10:00:00",
  "status": 400,
  "error": "Bad Request",
  "message": "customerEmail: customerEmail must be a valid email address"
}
```
