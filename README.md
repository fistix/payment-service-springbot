## Payments Service (Java 21 / Spring Boot 3)

This project is a production-style payments service built with **Java 21** and **Spring Boot 3**, designed as a reference codebase for modern Spring backend development.  
It demonstrates clean layering, idempotent payment APIs, strong observability, database migrations, GraphQL integration, and patterns like the transactional outbox.

---

## Quick Description 

Production-style payments service built with Java 21 and Spring Boot 3, showcasing clean layered architecture, idempotent APIs, and robust observability.  


---

## Tech Stack

- **Language**: Java 21  
- **Framework**: Spring Boot 3.x  
- **Build**: Maven  
- **Persistence**: Spring Data JPA / Hibernate  
- **Databases**:
  - MySQL (main runtime profile)
  - H2 in MySQL mode (tests)
- **Migrations**: Flyway (versioned SQL in `db/migration`)  
- **API**:
  - REST (Spring MVC)
  - GraphQL (Spring for GraphQL)
- **Security**:
  - Spring Security
  - OAuth2 Resource Server (JWT-capable)
- **Observability**:
  - Spring Boot Actuator
  - Micrometer (Prometheus registry dependency)
  - Correlation-ID logging via MDC
- **Patterns**:
  - Layered architecture (`controller -> service -> repository -> entity`)
  - Idempotency keys for safe retries
  - Transactional outbox for async processing
  - Global exception handling with Problem Details (RFC 7807)

---

## Architecture Overview

### Package Structure

- `com.example.payments`
  - `PaymentsServiceApplication` – Spring Boot entrypoint.
- `com.example.payments.controller`
  - `PaymentController` – REST endpoints for payment intents and webhooks.
  - `PaymentsGraphQlController` – GraphQL queries and mutations.
- `com.example.payments.service`
  - `PaymentService` – core business logic, idempotency, state transitions.
- `com.example.payments.repository`
  - `PaymentIntentRepository`
  - `PaymentTransactionRepository`
  - `IdempotencyKeyRepository`
- `com.example.payments.domain`
  - `PaymentIntent`, `PaymentTransaction`, `IdempotencyKey`
  - `PaymentIntentStatus`
- `com.example.payments.dto`
  - REST/GraphQL-facing DTOs and response models.
- `com.example.payments.config`
  - `CorrelationIdFilter`, `WebConfig`, GraphQL scalars, test security config.
- `com.example.payments.exception`
  - `GlobalExceptionHandler`, `NotFoundException`.
- `com.example.payments.outbox`
  - Outbox entity/service/processor for asynchronous processing.

### Layered Flow

1. **Controller layer**  
   - Validates and parses requests (REST or GraphQL).  
   - Delegates to `PaymentService`.  
   - Translates domain/service results into DTOs and HTTP/GraphQL responses.

2. **Service layer (`PaymentService`)**  
   - Enforces business rules:
     - Idempotent creation of payment intents.
     - Idempotent confirmation (no duplicate transactions).
     - Transaction history aggregation.
   - Coordinates repositories and outbox publishing under transactions.

3. **Repository / Persistence layer**  
   - Uses Spring Data JPA to load and persist entities.
   - Exposes high-level queries (e.g. `findByPaymentIntentIdOrderByCreatedAtAsc`).

4. **Domain layer**  
   - Encapsulates the data model and lifecycle:
     - `@PrePersist` / `@PreUpdate` hooks for timestamps and UUIDs.
     - Enum fields for intent status.

---

## Domain & Persistence

### PaymentIntent

- Table: `payment_intent`  
- Fields:
  - `id: String (UUID)` – primary key.
  - `amount: long` – typically minor units (e.g. cents).
  - `currency: String` – 3–10 chars (e.g. `USD`, `EUR`).
  - `customerId: String`
  - `description: String` (nullable)
  - `status: PaymentIntentStatus` – `REQUIRES_CONFIRMATION` or `CONFIRMED`.
  - `createdAt: Instant`, `updatedAt: Instant`.
- Behavior:
  - On insert, generates `id`, `createdAt`, `updatedAt` if missing.
  - On update, refreshes `updatedAt`.
- Indexes:
  - `idx_payment_intent_customer_id` on `customer_id` for lookups.

### PaymentTransaction

- Table: `payment_transaction`  
- Fields:
  - `id: String (UUID)` – primary key.
  - `paymentIntentId: String` – FK to `payment_intent.id`.
  - `provider: String` – default `"SIMULATED"`.
  - `providerRef: String` – random ref (UUID).
  - `status: String` – e.g. `"CONFIRMED"`.
  - `createdAt: Instant`.
- Mappings:
  - Many-to-one back to `PaymentIntent` (lazy).
  - Index: `idx_payment_transaction_intent_id` on `payment_intent_id`.
- Behavior:
  - On insert, generates `id`, `providerRef`, `createdAt` if missing.

### IdempotencyKey

- Table: `idempotency_key`  
- Fields:
  - `idempotencyKey: String` – primary key.
  - `paymentIntentId: String` – FK to `payment_intent.id`.
  - `createdAt: Instant`.
- Behavior:
  - On insert, initializes `createdAt` if null.

### Flyway Migrations

- Location: `src/main/resources/db/migration/`  
- `V1__init.sql`:
  - Creates `payment_intent`, `payment_transaction`, `idempotency_key`.
  - Uses InnoDB, proper PKs/FKs and indexes:
    - PK on `payment_intent.id`, `payment_transaction.id`, `idempotency_key.idempotency_key`.
    - FK `payment_transaction.payment_intent_id -> payment_intent.id`.
    - FK `idempotency_key.payment_intent_id -> payment_intent.id`.
    - Index on `payment_intent.customer_id`.
    - Index on `payment_transaction.payment_intent_id`.
  - Compatible with MySQL and H2 (MySQL mode).

---

## Service Layer and Idempotency

### PaymentService

**Methods:**

- `createIntent(String idempotencyKey, CreatePaymentIntentRequest request)`  
  - Checks `IdempotencyKeyRepository`:
    - If the key exists, loads the associated intent and returns it with `idempotentReplay = true`.
    - If not, creates a new `PaymentIntent` in `REQUIRES_CONFIRMATION`, saves an `IdempotencyKey`, enqueues an outbox message, and returns `idempotentReplay = false`.

- `confirmIntent(String intentId)`  
  - Loads the `PaymentIntent`:
    - If not found, throws `NotFoundException`.
    - If already `CONFIRMED`, treats the request as a replay and does **not** create a new transaction.
    - If not confirmed:
      - Transitions to `CONFIRMED`.
      - Ensures a single `PaymentTransaction` exists (no duplicates on retries).

- `getIntent(String intentId)`  
  - Loads intent and its ordered transaction history and returns a `PaymentIntentResponse`.

All mutating methods are annotated with `@Transactional` to guarantee consistency of intent, idempotency key, outbox, and transactions.

---

## REST API

### Endpoints (`PaymentController`)

- `POST /v1/payments/intents`
  - Requires `Idempotency-Key` header.
  - Body: `CreatePaymentIntentRequest` JSON.
  - Responses:
    - `201 Created` for a new intent (with `Location: /v1/payments/{id}`).
    - `200 OK` for idempotent replay (same intent returned).

- `POST /v1/payments/{id}/confirm`
  - Confirms a payment intent.
  - Idempotent: multiple requests do not create multiple transactions.
  - `200 OK` with the (possibly updated) intent.

- `GET /v1/payments/{id}`
  - Returns intent plus `transactions` history.
  - `200 OK` or `404 Not Found`.

- `POST /v1/payments/webhooks/provider`
  - Accepts arbitrary JSON payload from providers.
  - Logs payload with correlation ID.
  - Returns `200 OK`.

### DTOs

- `CreatePaymentIntentRequest` – validated input structure.
- `PaymentIntentResponse` – includes base fields, `idempotentReplay`, and optional transactions.
- `ConfirmPaymentResponse` – reuses the intent response shape.
- `PaymentTransactionResponse` – transaction snapshots.

---

## GraphQL API

### Schema

- Located at: `src/main/resources/graphql/schema.graphqls`.
- Defines:
  - `PaymentIntent`, `PaymentTransaction`, `PaymentIntentStatus`.
  - `CreatePaymentIntentInput`, `CreatePaymentIntentPayload`.
  - Root operations:
    - `Query.paymentIntent(id: ID!): PaymentIntent`
    - `Mutation.createPaymentIntent(input: CreatePaymentIntentInput!): CreatePaymentIntentPayload!`
    - `Mutation.confirmPaymentIntent(id: ID!): PaymentIntent!`
- Current schema does **not** define any `Subscription` type.
- Uses a `DateTime` scalar (via `graphql-java-extended-scalars`) bound to `OffsetDateTime` at the boundary while internal entities use `Instant`.

### Controller

- `PaymentsGraphQlController`:
  - `@QueryMapping paymentIntent(id)`
  - `@MutationMapping createPaymentIntent(input)`
  - `@MutationMapping confirmPaymentIntent(id)`
  - Adapts `PaymentIntentResponse` and `PaymentTransactionResponse` into GraphQL-specific DTOs (`GraphQlPaymentIntent`, `GraphQlPaymentTransaction`) and converts `Instant` → `OffsetDateTime`.

---

## Correlation ID & Logging

### Filter

- `CorrelationIdFilter` in `com.example.payments.config`:
  - Reads `X-Correlation-Id` from the incoming request.
  - If missing, generates a new UUID.
  - Stores it in MDC under key `correlationId`.
  - Adds `X-Correlation-Id` header to the response.
  - Ensures MDC is cleared after the request completes.

### Registration & Pattern

- `WebConfig` registers the filter at highest precedence with a `FilterRegistrationBean`.
- `application.properties` sets:

  ```properties
  logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss.SSS} %5p [%X{correlationId}] %logger{36} - %msg%n
  ```

This makes it easy to correlate all log lines for a single request across services and external systems.

---

## Global Exception Handling

`GlobalExceptionHandler` (in `com.example.payments.exception`) is a `@ControllerAdvice` that:

- Returns **Problem Details** (Spring 6 `ProblemDetail`) JSON for:
  - Validation failures (`400 Bad Request`) with a map of field errors.
  - Missing required headers (`400 Bad Request`).
  - Domain not found (`404 Not Found` via `NotFoundException`).
  - Unmapped routes or static resources (`404 Not Found`).
  - Unexpected errors (`500 Internal Server Error`, with errors logged).

This standardizes error responses and keeps client integrations consistent.

---

## Outbox Pattern

The project includes an **outbox** mechanism under `com.example.payments.outbox`:

- **Outbox entity/table** – stores messages about domain events that must be handled asynchronously.
- **OutboxService** – `enqueue(type, payload)` is called from within the same transaction as `PaymentIntent` creation:
  - Guarantees that if a payment intent is persisted, the outbox event is also recorded.
- **OutboxProcessor** – scheduled component that polls pending jobs and delegates batch processing.
- **OutboxProcessingService** – applies the processing workflow:
  - Locks the next batch of eligible jobs.
  - Marks jobs as `PROCESSING`.
  - Invokes external side effects (currently via `ProviderPaymentService`).
  - Marks jobs `DONE` on success.
  - Applies retry/backoff and eventually marks jobs `FAILED` after the max attempt count.

This demonstrates a production-relevant way to avoid dual-write problems between the database and external systems.

---

## Security & Profiles

- **Runtime security**:
  - Spring Security + OAuth2 resource server are wired in via starters and can be configured for JWT validation.
- **Test profile (`test`)**:
  - `TestSecurityConfig` is annotated with `@TestConfiguration` and permits all HTTP requests, disabling CSRF.
  - Tests activate the `test` profile and import this configuration.

### Database Profiles

- **Default** (MySQL):
  - `application.properties` configures MySQL datasource and `spring.jpa.hibernate.ddl-auto=validate`.
  - Flyway manages schema.
- **Test** (H2 in MySQL mode):
  - Test `application.properties` / `application.yml` point to `jdbc:h2:mem:testdb;MODE=MySQL;...`.
  - The same Flyway migrations run on H2 for tests, ensuring schema parity.
- **Local**:
  - `application-local.properties` currently uses MySQL settings as well.
  - There are commented H2 properties in that file, but the active local profile is **not** currently configured to run on H2.

---

## Testing

Key tests:

- `PaymentServiceTest`
  - Verifies:
    - Idempotent intent creation with a given idempotency key.
    - Idempotent confirmation (exactly one transaction even after retries).
- `PaymentControllerTest`
  - Ensures missing `Idempotency-Key` header on `POST /v1/payments/intents` yields `400 Bad Request`.
- `PaymentsServiceApplicationTests`
  - Basic Spring context load under `test` profile.

Run tests with:

```bash
./mvnw test
# or explicitly
./mvnw test -Dspring.profiles.active=test
```

---

## Running the Application

### With MySQL (default profile)

```bash
export DB_URL="jdbc:mysql://localhost:3306/payments_service?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="payments"
export DB_PASSWORD="payments"

./mvnw spring-boot:run
```

### Local profile note

The `local` profile currently points to MySQL via `src/main/resources/application-local.properties`.
If you run:

```bash
SPRING_PROFILES_ACTIVE=local ./mvnw spring-boot:run
```

you will still use MySQL unless you first switch the active datasource properties in that file to the commented H2 configuration.

---

## How to Use the Service

This project currently exposes backend APIs only. There is **no frontend UI** bundled with the service.

### Access Notes

- **REST payment endpoints** (`/v1/payments/intents`, `/v1/payments/{id}`, `/v1/payments/{id}/confirm`) require JWT authentication in both the default and `local` profiles.
- **Webhook endpoint** `POST /v1/payments/webhooks/provider` is public.
- **GraphiQL** is enabled at `/graphiql`.
- Under the **`local`** profile, both `GET /graphql` and `POST /graphql` are permitted without authentication.
- Under the default non-local runtime profile, the GraphiQL page is accessible, but GraphQL operations sent to `/graphql` still require JWT authentication.

### REST Examples

Create a payment intent:

```bash
curl -i -X POST http://localhost:8080/v1/payments/intents \
  -H "Authorization: Bearer <jwt>" \
  -H "Idempotency-Key: demo-key-001" \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 1500,
    "currency": "USD",
    "customerId": "cust_123",
    "description": "Order 1001"
  }'
```

Get a payment intent:

```bash
curl -i http://localhost:8080/v1/payments/<intentId> \
  -H "Authorization: Bearer <jwt>"
```

Confirm a payment intent:

```bash
curl -i -X POST http://localhost:8080/v1/payments/<intentId>/confirm \
  -H "Authorization: Bearer <jwt>"
```

Replay the same create request with the same `Idempotency-Key` to get the same intent back. The service returns `200 OK` for the replay and sets `idempotentReplay=true` in the response body.

Public provider webhook example:

```bash
curl -i -X POST http://localhost:8080/v1/payments/webhooks/provider \
  -H "Content-Type: application/json" \
  -d '{
    "provider": "SIMULATED",
    "event": "payment.updated",
    "intentId": "pi_demo_123"
  }'
```

### GraphQL / GraphiQL Examples

If you start the app with the `local` profile, open:

```text
http://localhost:8080/graphiql
```

Available GraphQL operations in the current codebase:

- `paymentIntent(id: ID!)`
- `createPaymentIntent(input: CreatePaymentIntentInput!)`
- `confirmPaymentIntent(id: ID!)`
- No GraphQL subscriptions are currently implemented

Create a payment intent:

```graphql
mutation CreateIntent {
  createPaymentIntent(
    input: {
      amount: 1500
      currency: "USD"
      customerId: "cust_123"
      description: "Order 1001"
      idempotencyKey: "gql-demo-key-001"
    }
  ) {
    idempotentReplay
    intent {
      id
      amount
      currency
      customerId
      description
      status
      createdAt
      updatedAt
      transactions {
        id
        provider
        providerRef
        status
        createdAt
      }
    }
  }
}
```

Confirm a payment intent:

```graphql
mutation ConfirmIntent {
  confirmPaymentIntent(id: "REPLACE_WITH_INTENT_ID") {
    id
    status
    transactions {
      id
      provider
      providerRef
      status
      createdAt
    }
  }
}
```

Fetch a payment intent:

```graphql
query GetIntent {
  paymentIntent(id: "REPLACE_WITH_INTENT_ID") {
    id
    amount
    currency
    customerId
    description
    status
    createdAt
    updatedAt
    transactions {
      id
      provider
      providerRef
      status
      createdAt
    }
  }
}
```

You can also call GraphQL directly with `curl` in the `local` profile:

```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "query GetIntent($id: ID!) { paymentIntent(id: $id) { id status transactions { id status } } }",
    "variables": {
      "id": "REPLACE_WITH_INTENT_ID"
    }
  }'
```

Create a payment intent with `curl`:

```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "mutation CreateIntent($input: CreatePaymentIntentInput!) { createPaymentIntent(input: $input) { idempotentReplay intent { id amount currency customerId description status createdAt updatedAt transactions { id provider providerRef status createdAt } } } }",
    "variables": {
      "input": {
        "amount": 1500,
        "currency": "USD",
        "customerId": "cust_123",
        "description": "Order 1001",
        "idempotencyKey": "gql-demo-key-001"
      }
    }
  }'
```

Confirm a payment intent with `curl`:

```bash
curl -X POST http://localhost:8080/graphql \
  -H "Content-Type: application/json" \
  -d '{
    "query": "mutation ConfirmIntent($id: ID!) { confirmPaymentIntent(id: $id) { id status transactions { id provider providerRef status createdAt } } }",
    "variables": {
      "id": "REPLACE_WITH_INTENT_ID"
    }
  }'
```

Notes about the GraphQL model:

- `amount` is exposed as `Float` in the GraphQL schema, even though the service stores it internally as a `long`.
- `idempotencyKey` is part of the GraphQL input object, not a header.
- `transactions` is always returned as a list in GraphQL.
- Subscriptions are not supported at this time.

### Suggested End-to-End Flow

1. Start the application.
2. Create a payment intent using REST or GraphQL.
3. Store the returned `id`.
4. Fetch the intent to inspect its initial `REQUIRES_CONFIRMATION` state.
5. Confirm the intent.
6. Fetch it again to verify `status=CONFIRMED` and that a single transaction exists.
7. Repeat the same confirm call to verify idempotent behavior.
8. Repeat the same create call with the same idempotency key to verify replay behavior.

---

## Why This Repo is a Good Reference

This codebase is intentionally structured to showcase:

- Clean hexagonal-ish layering and separation of concerns.
- Production-grade API behavior (idempotency, safe retries, outbox).
- Realistic schema evolution with Flyway.
- Observability best practices (Actuator + correlation IDs).
- Mixed API styles (REST + GraphQL) sharing a common domain.
- Sensible testing of both service and controller layers under a dedicated test profile.

It is a solid starting point or reference for anyone evaluating or interviewing a **Java Spring Boot backend developer** or looking for a blueprint for similar services.
