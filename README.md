# CarPlace — Pre-Purchase Vehicle Inspection Marketplace

**CarPlace** is a distributed, multi-protocol Service-Oriented Computing (SOC) used-car marketplace with integrated independent pre-purchase inspections. Visitors can browse listings freely, client accounts can both buy (book certified mechanic checks, track inspection timelines, download PDF reports) and sell (publish listings with photos), garages manage schedules and 13-point reports, and administrators oversee verification and platform analytics.

---

## Key Capabilities by Role

| Role | Capabilities |
|---|---|
| **Guest** | Browse `/` with vertical search & filters (brand, model, city, fuel, gearbox, budget, mileage), inspect car details & seller contact (`/cars/:id`), explore verified garages (`/garages`), and read `/how-it-works`. |
| **Client (`BUYER` / `SELLER`)** | **Buy & Inspect:** Book garage inspections (`/book`), track live status timelines (`/dashboard/tickets`), receive real-time SSE notifications, download certified PDF reports, and rate garages.<br>**Sell:** Publish cars with photos (`/sell`), manage listings (`/dashboard/listings`), and confirm or decline inspection visits (`/dashboard/bookings`). |
| **Garage (`GARAGE`)** | Manage profile, working hours, and compliance documents; accept, schedule, and start inspection jobs; submit immutable 13-category reports and amendments. |
| **Admin (`ADMIN`)** | Approve or suspend garages, manage user accounts and inspection packages, inspect analytics, and export audit logs. |

---

## Architecture

```mermaid
flowchart TB
  Browser["Browser (Angular 19 SPA)"] -->|HTTP :3000| FE["frontend (Nginx)"]
  FE -->|Proxy /api, /graphql, /ws, /docs, /actuator| GW["api-gateway (:8080)"]
  Browser -->|Direct API :8080| GW

  GW -->|REST /api/**| REST["rest-service (:8081)"]
  GW -->|GraphQL /graphql| GQL["graphql-service (:8083)"]
  GW -->|SOAP /ws/**| SOAP["soap-service (:8082)"]
  GW -->|SSE & REST /api/notifications/**| NOTIF["notification-service (:8084)"]
  GW -->|REST Multipart /api/documents/**| DOC["document-service (:8085)"]
  GW -->|REST Workflows /api/workflows/**| ORCH["orchestrator-service (:8086)"]

  REST -->|SOAP/XML| SOAP
  REST -->|gRPC :9090| GRPC["grpc-service (:9090 / health :9091)"]
  GQL -->|REST + Batch| REST
  NOTIF -->|gRPC Subscribe| GRPC
  NOTIF -->|Internal REST| REST
  DOC -->|Internal REST| REST
  ORCH -->|REST + SOAP + Notifications| REST
  ORCH -->|SOAP/XML| SOAP
  ORCH -->|Internal REST| NOTIF

  REST --- PG[("PostgreSQL 15 (:5432)")]
  SOAP --- PG
  NOTIF --- PG
  DOC --- PG
  ORCH --- PG
  GRPC --- PG
```

### Microservices

| Service | Port(s) | Protocol | Database | Responsibility |
|---|---|---|---|---|
| `api-gateway` | `8080` | HTTP Reverse Proxy | — | Single entry point: RS256 JWT verification, CORS, rate limiting, `/api/internal/**` isolation, unbuffered SSE proxy, aggregated health. |
| `rest-service` | `8081` | REST / JSON + OpenPDF | `rest_db` | Core marketplace domain, RS256 auth + JWKS, bookings, 13-point reports, PDF export, reviews, analytics. |
| `soap-service` | `8082` | SOAP 1.1 / XML | `soap_db` | Contract-first WSDL/XSD garage accreditation registry & certified inspection records. |
| `graphql-service` | `8083` | GraphQL + `@BatchMapping` | — | Federated BFF for dashboards & vehicle history with query depth/complexity limits. |
| `grpc-service` | `9090` / `9091` | gRPC / Protobuf | `grpc_db` | Durable inspection event streaming with replay and deduplication. |
| `notification-service` | `8084` | REST + SSE + gRPC Client | `notification_db` | Persists gRPC events per user and pushes live updates via single-use SSE tickets. |
| `document-service` | `8085` | REST Multipart | `document_db` | Magic-byte validated uploads, SHA-256 checksums, and HMAC-signed downloads. |
| `orchestrator-service` | `8086` | REST + Resilience4j | `orchestrator_db` | Multi-step workflows (booking, garage onboarding, report certification) with retries, circuit breakers, and compensation. |
| `frontend` | `3000` | Angular 19 + Nginx | — | Standalone Angular SPA with lazy-loaded routes, light/dark theme, live slot picker, and SSE notifications. |

**Tech Stack:** Java 21, Spring Boot `4.2.0`, Spring Cloud `2026.0.0`, Angular `19.2`, PostgreSQL `15`, Flyway, Resilience4j `2.2.0`, OpenPDF `2.0.3`, Docker Compose v2.

---

## Quick Start (Docker)

### Prerequisites
- Docker & Docker Compose v2 (Docker Desktop on Windows/macOS)
- Git

### 1. First Run (Build & Start)

```bash
cp .env.example .env
docker compose up --build -d
```

Helper scripts are also available:
- **Windows (PowerShell):** `.\scripts\up.ps1`
- **Linux / macOS:** `./scripts/up.sh`

### 2. Subsequent Runs (No Rebuild Needed)

```bash
# Start using existing built images
docker compose up -d

# Rebuild only a specific service after code changes (e.g. frontend)
docker compose up -d --build --no-deps frontend
```

### 3. Stop

```bash
docker compose down      # Stop containers (keeps database & uploads)
docker compose down -v   # Stop and wipe all volumes
```

### Access URLs
- **Web App:** http://localhost:3000
- **API Gateway:** http://localhost:8080
- **Swagger UI:** http://localhost:8080/docs/ui
- **GraphiQL:** http://localhost:8080/graphiql
- **SOAP WSDL:** http://localhost:8080/ws/garageVerification.wsdl

---

## Demo Accounts

When `SPRING_PROFILES_ACTIVE=dev` is set in `.env` (default), `DevDemoSeeder` seeds sample listings and accounts:

| Role | Email | Password |
|---|---|---|
| **Client** *(Buy & Sell)* | `buyer@autoinspect.tn` / `seller@autoinspect.tn` | `AutoInspect2026!` |
| **Garage** | `garage@autoinspect.tn` *(and `garage-marsa@autoinspect.tn`, `garage-ariana@autoinspect.tn`, `garage-megrine@autoinspect.tn`, `garage-manouba@autoinspect.tn`)* | `AutoInspect2026!` |
| **Admin** | `admin@autoinspect.tn` | `AdminChangeMe2026!` |

---

## Local Development & Testing

**Prerequisites for local runs without Docker:** JDK 21, Maven 3.9+, Node.js 22+.

```bash
# Run all backend unit & integration tests (H2 PostgreSQL mode + Flyway)
mvn -B verify

# Run end-to-end smoke tests against a running stack
./scripts/smoke-test.sh        # Linux / macOS
.\scripts\smoke-test.ps1       # Windows PowerShell

# Frontend dev server (proxies /api, /graphql, /ws to localhost:8080)
cd frontend && npm start       # http://localhost:4200
```

---

## Project Structure

```text
.
├── api-gateway/           # Spring Cloud Gateway, JWT validation, CORS, rate limiting
├── rest-service/          # Core REST domain, auth/JWKS, bookings, 13-point reports, PDF
├── soap-service/          # SOAP 1.1 garage verification & certified inspection registry
├── graphql-service/       # GraphQL BFF with @BatchMapping and query limits
├── grpc-service/          # gRPC event stream server + PostgreSQL persistence
├── notification-service/  # gRPC subscriber, persisted notifications, SSE push
├── document-service/      # File uploads, magic-byte validation, HMAC downloads
├── orchestrator-service/  # Resilience4j multi-service workflows & reconciliation
├── frontend/              # Angular 19 SPA + Nginx configuration
├── proto/                 # Canonical Protobuf event definitions
├── infra/postgres/        # Multi-database initialization script
├── k8s/                   # Kubernetes deployment & service manifests
├── scripts/               # Startup, shutdown, and smoke-test scripts
└── docs/                  # Architecture, ERD, security, testing, and API docs
```

For detailed architecture, security, and API references, see [docs/](docs/).
