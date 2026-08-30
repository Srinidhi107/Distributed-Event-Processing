# Distributed Event Processing & Fraud Detection System

A fintech-style event-driven microservices backend where financial transactions are processed asynchronously via Apache Kafka and evaluated by a real-time fraud detection engine.

---

## Architecture

```
Client  ──►  [Event Analytics Engine]  ──►  PostgreSQL
                      │         ▲
 (transaction-topic)  │         │  (fraud-status-topic)
                      ▼         │
             [Fraud Detection Service] ──►  PostgreSQL
```

1. **Client** issues a transaction request via REST API.
2. **Event Analytics Engine** validates the transaction, stores it in PostgreSQL with status **`PENDING`**, and publishes `TransactionCreatedEvent` to Kafka (`transaction-topic`).
3. **Fraud Detection Service** consumes events in real time and evaluates fraud risk against configurable threshold rules.
4. **Fraud Detection Service** saves any suspicious alerts to PostgreSQL and publishes a `FraudEvaluatedEvent` back to Kafka (`fraud-status-topic`).
5. **Event Analytics Engine** consumes the evaluation result and automatically updates the transaction status in PostgreSQL from `PENDING` $\rightarrow$ **`APPROVED`** or **`FLAGGED`**.

---

## Tech Stack

- **Java 21**
- **Spring Boot 3.4.4** (Spring Web, Spring Data JPA, Spring Kafka, Spring Validation, Actuator)
- **Apache Kafka & ZooKeeper**
- **PostgreSQL 16**
- **Docker & Docker Compose**
- **Maven**
- **Lombok**

---

## Project Structure

```
Distributed-Event-Processing/
├── docker-compose.yml              # Local infrastructure (PostgreSQL, Kafka, ZooKeeper, Services)
├── event-analytics-engine/         # Transaction microservice & Kafka producer
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/fintech/event_analytics_engine/
│       ├── controller/             # Transaction REST controller
│       ├── dto/                    # Request & response transfer objects
│       ├── event/                  # Kafka event payloads
│       ├── exception/              # Global error handling
│       ├── kafka/                  # Kafka producer
│       ├── model/                  # Transaction JPA entity
│       ├── repository/             # Transaction JPA repository
│       └── service/                # Business logic
└── fraud-detection-service/        # Fraud detection microservice & Kafka consumer
    ├── Dockerfile
    ├── pom.xml
    └── src/main/java/com/fintech/fraud_detection/
        ├── consumer/               # Kafka event listener
        ├── controller/             # Fraud alert REST controller
        ├── dto/                    # ApiResponse wrapper
        ├── event/                  # Event schemas
        ├── exception/              # Global error handling
        ├── model/                  # FraudAlert JPA entity
        ├── repository/             # FraudAlert JPA repository
        └── service/                # Fraud evaluation & alert business logic
```

---

## Quick Start

### 1. Run Everything with Docker Compose (Recommended)

From the root directory:

```bash
docker compose up --build
```

Services exposed:
- **Transaction Service**: `http://localhost:8080`
- **Fraud Detection Service**: `http://localhost:8081`
- **PostgreSQL**: `localhost:5432`
- **Kafka Broker**: `localhost:9092`
- **ZooKeeper**: `localhost:2181`

### 2. Run Services Locally for Development

Start PostgreSQL and Kafka first (or run `docker compose up -d postgres zookeeper kafka`), then start each service:

**Terminal 1 — Transaction Service:**
```bash
cd event-analytics-engine
./mvnw spring-boot:run
```

**Terminal 2 — Fraud Detection Service:**
```bash
cd fraud-detection-service
./mvnw spring-boot:run
```

## Real-Time Frontend Dashboard

The project includes an interactive, dark-mode glassmorphic web dashboard to visualize the entire distributed event stream live:

- **Web Dashboard URL**: [http://localhost:8080](http://localhost:8080) (or open `dashboard/index.html` in any browser)
- **Features**:
  - **User Banking Portal**: Register, Login, Create Transactions with quick presets (`$250`, `$1,500`, `🚨 $15,000`, `🚨 $50,000`), and watch transaction statuses update in real time (`PENDING` $\rightarrow$ `APPROVED` or `FLAGGED`).
  - **Fraud Analyst Portal**: Live suspicious activity triage feed, KPI summary cards (`Flagged`, `Under Review`, `Resolved`), and one-click alert resolution.
  - **⚡ Live Simulation Mode**: Automatically runs a sequence of transactions across Kafka to showcase real-time event streaming and fraud detection.

---

## Interactive Swagger UI / OpenAPI Documentation

Both microservices come with built-in interactive Swagger UI documentation for browser testing:

- **Transaction Service Swagger UI**: [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html) *(Supports JWT Bearer Token Authorization)*
- **Fraud Detection Service Swagger UI**: [http://localhost:8081/swagger-ui.html](http://localhost:8081/swagger-ui.html)
- **OpenAPI JSON Docs**: `http://localhost:8080/v3/api-docs` & `http://localhost:8081/v3/api-docs`

---

## API Endpoints

### Authentication Service (`http://localhost:8080`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user (`username`, `email`, `password`) & return JWT |
| `POST` | `/api/auth/login` | Authenticate user credentials & return JWT |

### Transaction Service (`http://localhost:8080`)
*(Requires header: `Authorization: Bearer <your_jwt_token>`)*

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/transactions` | Create a new transaction for authenticated user & publish Kafka event |
| `GET` | `/transactions` | List all transactions for authenticated user |
| `GET` | `/transactions/{id}` | Get transaction by ID (scoped to owner) |
| `PUT` | `/transactions/{id}?amount=...` | Update transaction amount (scoped to owner) |
| `DELETE` | `/transactions/{id}` | Delete transaction (scoped to owner) |
| `GET` | `/actuator/health` | Service health status (public) |

### Fraud Detection Service (`http://localhost:8081`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/fraud-alerts` | List all fraud alerts (optional filters: `?status=FLAGGED`, `?userId=user_1`) |
| `GET` | `/fraud-alerts/{id}` | Get alert by alert ID |
| `GET` | `/fraud-alerts/transaction/{transactionId}` | Get fraud alert for a specific transaction |
| `GET` | `/fraud-alerts/count` | Get alert count (optional filter: `?status=FLAGGED`) |
| `PATCH` | `/fraud-alerts/{id}/status?status=RESOLVED` | Update alert status (`FLAGGED`, `UNDER_REVIEW`, `RESOLVED`) |
| `GET` | `/actuator/health` | Fraud service health check |
