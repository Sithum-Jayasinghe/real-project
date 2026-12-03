# AI-Assisted Development

This document records how AI coding assistance was used throughout the project,
as required by the portfolio brief.

## Tools Used

| Tool | Purpose |
|---|---|
| Kiro AI (Claude) | Architecture design, code generation, debugging, code review |

---

## How AI Was Used at Each Stage

### Stage 1 — Architecture and Setup
AI explained the microservices architecture in plain English before any code was written.
It recommended YAML-based Kafka configuration over a Java `@Configuration` class as the
simpler, more idiomatic Spring Boot approach — a decision that avoided unnecessary boilerplate.

### Stage 2 — Database Design
AI generated the full SQL scripts for `order_db` and `inventory_db`, including primary keys,
foreign keys within each service boundary, CHECK constraints, indexes, and idempotency table
(`processed_orders`). It also identified that cross-database foreign keys would couple the
microservices and explicitly avoided them.

### Stage 3 — Order Service
AI generated the full Order Service: JPA entities, Spring Data repository, service layer,
REST controller, Bean Validation DTOs, global exception handler, Swagger annotations, and
a no-op event publisher placeholder. It caught a schema validation failure caused by an
old table schema leftover from a previous project and fixed it by recreating both databases.

### Stage 4 — Inventory Service
AI generated the Inventory Service including the `InventoryProcessor` with pessimistic
write locking (`SELECT ... FOR UPDATE`) to prevent concurrent overselling, and the
`ProcessedOrder` idempotency guard to prevent duplicate stock deductions from Kafka
message redelivery.

### Stage 5 — Kafka Integration
AI chose YAML-based Spring Boot autoconfiguration (`spring.kafka.*`) over a manual Java
`KafkaConfig` class after the initial Java config attempt introduced unnecessary complexity
and was rejected. AI caught and fixed: a duplicate `logging:` YAML key causing a
`DuplicateKeyException`, a missing `group.id` in the test config, and a missing
`value-serializer` in the embedded Kafka test producer config. The embedded Kafka test
(`@EmbeddedKafka`) was debugged across three separate config fixes before passing.

### Stage 6 — API Testing
AI generated the full Postman collection with 15 requests covering all endpoints,
both success and error cases, and all three order status paths (CONFIRMED, REJECTED
by insufficient stock, REJECTED by unknown product).

### Stage 7 — Docker and Docker Compose
AI wrote multi-stage Dockerfiles (Maven build stage + JRE runtime stage) for both services,
and a five-container docker-compose stack. It debugged two issues:
- MySQL healthcheck used wrong flag syntax (`-proot` vs `--password=root`) — fixed by using
  the short flag form with explicit host/user: `mysqladmin ping -h127.0.0.1 -uroot -proot`.
- Kafka healthcheck script (`kafka-broker-api-versions.sh`) exits with code 1 even on success
  — fixed by switching to `kafka-topics.sh --list` which exits 0.
- Seed data for `inventory_db` only inserted one row because the `WHERE NOT EXISTS` guard
  blocked all rows after the first — fixed with `INSERT IGNORE`.

### Stage 8 — GitHub Actions
AI generated the CI workflow with separate build and test steps for each service, MySQL
service container for future integration tests, test report artifact uploads, and JAR artifact
uploads.

---

## Code Review Observations (AI-Generated)

The AI identified and applied these patterns proactively:

1. **Idempotent consumers** — both the Order Service (`applyInventoryResult` skips non-PENDING
   orders) and Inventory Service (`ProcessedOrder` table) guard against Kafka at-least-once
   redelivery without any manual duplicate detection logic in the caller.

2. **Database-per-service** — `product_id` in `order_items` is a plain `BIGINT` with a comment
   explaining the deliberate absence of a cross-database foreign key.

3. **No secrets in config** — all credentials and URLs are environment variables with safe
   localhost defaults, never hardcoded values in committed files.

4. **Test isolation** — unit tests (Mockito, `@ExtendWith(MockitoExtension.class)`) have zero
   Spring context overhead. Web layer tests (`@WebMvcTest`) load only the controller slice.
   The Kafka integration test (`@EmbeddedKafka`, `@SpringBootTest`) is the only test that
   starts a full context, and it is in its own class so it doesn't slow the others.

5. **Pessimistic locking** — `findByIdForUpdate` uses `@Lock(LockModeType.PESSIMISTIC_WRITE)`
   so two concurrent orders cannot race to oversell the same product.
