# Free Deployment Guide

This project deploys entirely on free tiers: TiDB Cloud (MySQL), Upstash (Kafka),
Render (backend), Vercel (frontend). No AWS.

## Architecture After Deployment

```
Browser → Vercel (React frontend)
              │
              ├── /api/orders   → Render: order-service   → TiDB (order_db)
              │                        ↕ Upstash Kafka (order-events)
              └── /api/products → Render: inventory-service → TiDB (inventory_db)
                                       ↕ Upstash Kafka (inventory-events)
```

## Step 1 — TiDB Cloud (MySQL)

**Link:** https://tidbcloud.com (sign up with GitHub)

1. Create Cluster → **Serverless/Starter** ($0 plan)
2. Name: `smart-order`, Region: closest to you
3. Monthly Spending Limit: **$0**
4. Cluster → **Connect** → set a password
5. Copy: Host, Port (4000), Username
6. **Network Access** → allow from anywhere (0.0.0.0/0)
7. Create the schemas: connect with MySQL Workbench and run
   `database/order_db.sql` and `database/inventory_db.sql`
   (or the TiDB-compatible variants — TiDB may reject FK constraints)

**Save:** Host, Username, Password

## Step 2 — Upstash Kafka

**Link:** https://console.upstash.com (login with GitHub)

1. Kafka → **Create Cluster** (free quota: 10,000 messages/day)
2. Topics tab → create `order-events` and `inventory-events`
3. Credentials → copy Endpoint, Username, Password

**Save:** Bootstrap URL, Username, Password

## Step 3 — Render (backend)

**Link:** https://render.com (sign up with GitHub)

1. New + → **Blueprint** → select repo
2. `render.yaml` defines both services
3. Set environment variables per service:

| Variable | Value |
|---|---|
| `DB_URL` | `jdbc:mysql://<TIDB_HOST>:4000/order_db?useSSL=true&enabledTLSProtocols=TLSv1.2,TLSv1.3` (inventory_db for the other service) |
| `DB_USERNAME` / `DB_PASSWORD` | TiDB credentials |
| `KAFKA_BOOTSTRAP_SERVERS` | Upstash endpoint |
| `KAFKA_SECURITY` | `SSL` |
| `KAFKA_SASL_MECHANISM` | `SCRAM-SHA-256` |
| `KAFKA_JAAS` | `org.apache.kafka.common.security.plain.PlainLoginModule required username="<UPSTASH_USER>" password="<UPSTASH_PASS>";` |
| `CORS_ORIGINS` | Vercel frontend URL (after Step 4) |

4. Apply → ~10 min build per service
5. Free tier sleeps after 15 min idle; first request wakes it (~30s)

## Step 4 — Vercel (frontend)

**Link:** https://vercel.com (sign up with GitHub)

1. Add New → Project → import the repo
2. Root Directory: `frontend`, Framework: Vite
3. Environment Variables:
   - `VITE_API_ORDERS` = https://order-service-xxxx.onrender.com
   - `VITE_API_PRODUCTS` = https://inventory-service-xxxx.onrender.com
4. Deploy
5. Add the Vercel URL to `CORS_ORIGINS` on both Render services → redeploy

## Verify

- `https://<inventory-service>.onrender.com/api/products` → JSON product list
- Open the Vercel URL → place an order → watch status flip PENDING → CONFIRMED

## Notes

- `KAFKA_SECURITY` etc. default to PLAINTEXT locally, so `docker compose up` still works unchanged.
- TiDB ignores MySQL CHECK constraints and may need FK lines removed —
  the deployment SQL variant lives in `database/init/` (already FK-safe via plain CREATE).
- Everything above is $0: TiDB free quota, Upstash 10k msgs/day, Render free web services, Vercel free.
