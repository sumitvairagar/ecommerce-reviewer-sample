# Domain Rules — E-Commerce Ordering System

This document captures the business rules and invariants that every contributor must understand.
It serves as the "tribal knowledge" a team lead would share with a new engineer.

---

## 1. Order Idempotency

**Rule:** Order creation is idempotent on `idempotencyKey`. The same key must never produce two distinct orders.

**Rationale:** Clients retry on network failures. Without idempotency, a timeout + retry creates duplicate orders and double-charges the customer. The `idempotencyKey` is a client-generated UUID that uniquely identifies the *intent* to place an order.

**Implementation:** The order-service enforces a unique constraint on `idempotencyKey`. If a duplicate is received, it returns the existing order (HTTP 200) rather than creating a new one.

---

## 2. Never Oversell

**Rule:** A stock reservation must fail atomically if available quantity is insufficient. Quantity must never go negative.

**Rationale:** Overselling leads to cancelled orders, refund costs, and customer trust damage. The inventory-service owns the source of truth for available stock.

**Implementation:** The `reserve` operation uses an atomic compare-and-decrement (optimistic locking or atomic DB update with a WHERE clause). If the row update affects zero rows, the reservation is rejected with HTTP 409.

---

## 3. Publish After Commit

**Rule:** The `OrderCreated` event is published to Kafka only AFTER the order is successfully persisted and the transaction is committed.

**Rationale:** If we publish first and then fail to save, downstream consumers (inventory, analytics, notifications) act on an order that doesn't exist. This creates ghost inventory decrements and confusing audit trails.

**Implementation:** The order-service uses a `@TransactionalEventListener(phase = AFTER_COMMIT)` or publishes explicitly after the transaction commits. Never publish inside the transaction boundary.

---

## 4. Idempotent Consumers

**Rule:** All Kafka consumers must be idempotent. Processing the same event twice must not produce side effects beyond the first processing.

**Rationale:** Kafka guarantees at-least-once delivery. Broker rebalances, consumer restarts, and offset commit failures all cause redelivery. A non-idempotent consumer double-decrements stock or sends duplicate emails.

**Implementation:** The inventory-service consumer tracks processed `orderId` values. Before decrementing stock, it checks whether the order has already been processed. If yes, it acknowledges the message without action.

---

## 5. Money as Integer Minor Units

**Rule:** All monetary values are stored and transmitted as integers in minor units (cents for USD). Floats and doubles are forbidden for money.

**Rationale:** IEEE 754 floating point cannot represent all decimal fractions exactly. `0.1 + 0.2 ≠ 0.3` in floating point. Financial calculations accumulate rounding errors that cause ledger discrepancies.

**Implementation:** Use `long` or `int` for money fields. The field name should include the unit (e.g., `priceInCents`). Formatting for display is a frontend concern only.

---

## 6. Cross-Service Timeout

**Rule:** Every HTTP call between services must specify both a connect timeout and a read timeout.

**Rationale:** Without timeouts, a hung downstream service causes thread pool exhaustion and cascading failure upstream. Explicit timeouts let the caller fail fast, return an error to the user, and free resources.

**Implementation:** The order-service's `RestClient` (or `RestTemplate`) is configured with explicit connect (2s) and read (5s) timeouts.

---

## 7. No PII in Logs

**Rule:** Never log personally identifiable information. `customerId` may be logged as an opaque identifier; names, emails, addresses, and payment details must never appear in logs.

**Rationale:** Log aggregation systems are broadly accessible and often retained indefinitely. PII in logs creates GDPR/CCPA compliance risk and increases breach surface area.

**Implementation:** Log statements reference `customerId` (an opaque UUID) but never include customer names or contact information. Request/response logging filters or excludes sensitive fields.
