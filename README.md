# Distributed Event Processing & Fraud Detection System

A fintech-style event-driven microservices platform where financial transactions are processed asynchronously via Apache Kafka and evaluated in real time by an automated multi-rule fraud detection engine.

---

## Architecture

```
Client / Dashboard  ──►  [Event Analytics Engine (:8080)]  ──►  PostgreSQL
                                  │               ▲
             (transaction-topic)  │               │  (fraud-status-topic)
                                  ▼               │
                         [Fraud Detection Service (:8081)] ──►  PostgreSQL
```

1. **Client / Dashboard**: Authenticates via JWT and issues a payment transaction.
2. **Event Analytics Engine (`:8080`)**: Validates transaction, persists record in PostgreSQL with status **`PENDING`**, and publishes `TransactionCreatedEvent` to Kafka (`transaction-topic`).
3. **Fraud Detection Service (`:8081`)**: Consumes events in real time and evaluates composite risk scores (0–100) across 4 financial rules:
   - **High-Value Single Transfer** ($\ge ₹10,000$, $+75$ risk score $\rightarrow$ `FLAGGED`)
   - **Rapid-Fire Velocity Burst** ($> 3$ transactions within 60s $\rightarrow$ `FLAGGED`)
   - **Cumulative Hourly Limit** ($> ₹20,000$ per hour across split transfers $\rightarrow$ `FLAGGED`)
   - **Micro-Payment Card Probing** ($\le ₹2.00$ repeated probes $\rightarrow$ `UNDER_REVIEW`)
4. **Fraud Detection Service**: Persists flagged alerts with risk breakdown to PostgreSQL and emits a `FraudEvaluatedEvent` back to Kafka (`fraud-status-topic`).
5. **Event Analytics Engine**: Consumes evaluation event and automatically updates transaction status in PostgreSQL from `PENDING` $\rightarrow$ **`APPROVED`** or **`FLAGGED`**.

---

## Tech Stack

- **Java 21** & **Spring Boot 3.4.4** (Spring Web, Spring Security, Spring Data JPA, Spring Kafka, Validation, Actuator)
- **Apache Kafka & ZooKeeper** (Real-time distributed streaming & retry topics)
- **PostgreSQL 16** (Persistent data layer)
- **Docker & Docker Compose** (Containerized infrastructure & multi-stage builds)
- **JWT (JSON Web Tokens)** (Role-based security & stateless session management)
- **HTML5, Vanilla CSS, & JavaScript** (Interactive responsive web dashboard)
- **Maven** (Dependency management & automated test suites)

---

## Project Structure

```
Distributed-Event-Processing/
├── docker-compose.yml              # Local infrastructure (PostgreSQL, Kafka, ZooKeeper, Services)
├── dashboard/                      # Standalone frontend client (HTML, CSS, JS)
├── event-analytics-engine/         # Transaction microservice & Kafka producer (:8080)
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/java/com/fintech/event_analytics_engine/
│       ├── config/                 # App configuration
│       ├── consumer/               # Kafka listener for fraud status updates
│       ├── controller/             # Auth & Transaction REST APIs
│       ├── dto/                    # Request & response transfer objects
│       ├── event/                  # Kafka event schemas
│       ├── exception/              # Global error handling
│       ├── kafka/                  # Kafka transaction producer
│       ├── model/                  # User & Transaction JPA entities
│       ├── repository/             # JPA data repositories
│       ├── security/               # JWT authentication & Spring Security
│       └── service/                # Business logic & user management
└── fraud-detection-service/        # Fraud detection microservice & Kafka consumer (:8081)
    ├── Dockerfile
    ├── pom.xml
    └── src/main/java/com/fintech/fraud_detection/
        ├── config/                 # App configuration
        ├── consumer/               # Kafka transaction event consumer
        ├── controller/             # Fraud alert management REST APIs
        ├── dto/                    # API response models
        ├── event/                  # Event schemas
        ├── exception/              # Global error handling
        ├── model/                  # FraudAlert JPA entity
        ├── producer/               # Kafka evaluation result producer
        ├── repository/             # FraudAlert JPA repository
        └── service/                # Multi-rule scoring engine & alert triage
```

---

## Quick Start

### 1. Run with Docker Compose (Recommended)

From the root directory:

```bash
docker compose up --build
```

Services exposed:
- **Web Dashboard & Transaction Engine**: `http://localhost:8080`
- **Fraud Detection Service**: `http://localhost:8081`
- **PostgreSQL**: `localhost:5432`
- **Kafka Broker**: `localhost:9092`
- **ZooKeeper**: `localhost:2181`

---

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

---

## Real-Time Frontend Dashboard

The application includes a built-in web dashboard accessible directly at:
👉 **[http://localhost:8080](http://localhost:8080)**

### Key Capabilities:
1. **User Banking Portal**:
   - Create accounts and sign in with JWT authentication.
   - Send payments with Indian Rupee (`₹`) formatting.
   - Real-time transaction ledger reflecting live Kafka synchronization.
2. **Fraud Analyst Portal**:
   - Protected by Security Clearance authorization (`analyst_admin` / `admin123`).
   - Live triage activity stream with status filters (`All`, `Flagged`, `Under Review`, `Resolved`).
   - One-click case review and resolution workflow.
   - Live KPI summary metrics.
3. **Export Compliance Audit Reports**:
   - **`Export Report`** button to generate and download standard compliance audit CSV files containing full risk scores, evaluation rules, and timestamps.

---

## API Endpoints

### 1. Authentication Service (`http://localhost:8080`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Register a new user (`username`, `email`, `password`) & return JWT |
| `POST` | `/api/auth/login` | Authenticate user credentials & return JWT |

### 2. Transaction Service (`http://localhost:8080`)
*(Requires header: `Authorization: Bearer <your_jwt_token>`)*

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `POST` | `/transactions` | Create a new transaction for authenticated user & publish Kafka event |
| `GET` | `/transactions` | List all transactions for authenticated user |
| `GET` | `/transactions/{id}` | Get transaction by ID (scoped to owner) |
| `PUT` | `/transactions/{id}?amount=...` | Update transaction amount (scoped to owner) |
| `DELETE` | `/transactions/{id}` | Delete transaction (scoped to owner) |
| `GET` | `/actuator/health` | Service health check |

### 3. Fraud Detection Service (`http://localhost:8081`)

| Method | Endpoint | Description |
| :--- | :--- | :--- |
| `GET` | `/fraud-alerts` | List all fraud alerts (optional filters: `?status=FLAGGED`, `?userId=...`) |
| `GET` | `/fraud-alerts/{id}` | Get alert by alert ID |
| `GET` | `/fraud-alerts/transaction/{transactionId}` | Get fraud alert for a specific transaction |
| `GET` | `/fraud-alerts/count` | Get alert count (optional filter: `?status=FLAGGED`) |
| `PATCH` | `/fraud-alerts/{id}/status?status=RESOLVED` | Update alert status (`FLAGGED`, `UNDER_REVIEW`, `RESOLVED`) |
| `GET` | `/actuator/health` | Fraud service health check |

---

## Automated Test Suite

Run the full automated test suite (22 / 22 unit & integration tests) across both microservices:

```bash
# Test Transaction Engine
cd event-analytics-engine
./mvnw test

# Test Fraud Detection Engine
cd ../fraud-detection-service
./mvnw test
```
