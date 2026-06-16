# E-Commerce Monorepo

A minimal e-commerce ordering system for testing AI code reviewers.

## Architecture

```
├── order-service/       Spring Boot 3 — REST API + Kafka producer
├── inventory-service/   Spring Boot 3 — REST API + Kafka consumer
├── frontend/            React + Vite + TypeScript
└── docker-compose.yml   Kafka (KRaft) + all services
```

## Prerequisites

- Docker & Docker Compose
- Java 21 + Maven (for running tests locally)

## Run Everything

```bash
# Start all services (multi-stage Docker builds compile Java inside containers)
docker-compose up --build
```

The frontend is available at http://localhost:3000.

## API Endpoints

### Order Service (port 8080)

```
POST /orders  { "idempotencyKey": "uuid", "customerId": "c1", "sku": "SKU-WIDGET-001", "quantity": 2 }
GET  /orders/{id}
```

### Inventory Service (port 8081)

```
GET  /inventory/{sku}
POST /inventory/reserve  { "sku": "SKU-WIDGET-001", "quantity": 2 }
```

## Seeded Inventory

| SKU | Starting Quantity |
|-----|-------------------|
| SKU-WIDGET-001 | 100 |
| SKU-GADGET-002 | 50 |
| SKU-GIZMO-003 | 200 |

## Run Tests (requires Java 21 locally)

```bash
cd order-service && ./mvnw test
cd inventory-service && ./mvnw test
```

If you don't have Java 21 locally, tests run during the Docker build (remove `-DskipTests` from the Dockerfiles).

## Domain Rules

See [DOMAIN.md](DOMAIN.md) for business rules and invariants.
