# AutoInspect — Distributed Pre-Purchase Vehicle Inspection Platform

AutoInspect is a marketplace-first, multi-protocol Service-Oriented Computing (SOC) platform that connects used-car buyers, sellers, and certified inspection garages. Visitors browse the public marketplace and inspect full car specs or seller contact details without logging in, then sign in as a Buyer to book an independent pre-purchase inspection at a verified garage or register as a Seller to publish listings with photos.

---

## 1. Overview & User Roles

| Role | Responsibilities & Key Journey |
|---|---|
| **Guest (Unauthenticated)** | Browse `/` marketplace, filter by make/model/city/fuel/price/mileage/accident history, open `/cars/:id` full gallery & specs, view seller contact (`tel:` / optional `mailto:`), browse `/garages` + reviews and `/how-it-works`. |
| **Buyer (`BUYER`)** | Request a garage inspection from any listing (`/book?listingId=...`), pick a live slot, track status timeline (`/dashboard/tickets/:id`), receive real-time SSE notifications, download certified PDF reports, and submit 1–5 star reviews. |
| **Seller (`SELLER`)** | Click **Sell your car** (`/sell`) to publish vehicles with condition/accident history and 1–8 photos, manage listings (edit, mark sold, delete) on `/dashboard/listings`, and confirm or decline inspection visits on `/dashboard/bookings`. |
| **Garage (`GARAGE`)** | Apply for verification (synced with SOAP registry), manage profile & weekly availability schedules/exceptions, upload compliance documents, accept/assign/start/complete inspection tickets, draft and submit immutable 13-category reports, and record post-submission amendments. |
| **Admin (`ADMIN`)** | Approve, reject, or suspend garages; enable/disable user accounts; create/deactivate inspection packages; inspect platform analytics charts; and search/export CSV audit logs. |

---

## 2. Architecture Diagram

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
  GQL -->|REST + Batch Internal| REST
  NOTIF -->|gRPC Subscribe| GRPC
  NOTIF -->|Internal RBAC/Participants| REST
  DOC -->|Internal Access Check| REST
  ORCH -->|REST + SOAP + Notifications| REST
  ORCH -->|SOAP/XML| SOAP
  ORCH -->|Internal REST| NOTIF

  REST --- PG[("PostgreSQL 15 (:5432)\nrest_db | soap_db | notification_db\ndocument_db | orchestrator_db | grpc_db")]
  SOAP --- PG
  NOTIF --- PG
  DOC --- PG
  ORCH --- PG
  GRPC --- PG
```

---

## 3. Microservices Explained

| Service | Port(s) | Protocol(s) | Database | Purpose & Primary Callers |
|---|---|---|---|---|
| `rest-service` | `8081` | REST / JSON + OpenPDF | `rest_db` | Core domain, RS256 JWT + JWKS, bookings, 13-category reports, reviews, analytics. Called by gateway, GraphQL, orchestrator, document, notification. |
| `soap-service` | `8082` | SOAP 1.1 / XML + WSDL/XSD | `soap_db` | Authoritative garage verification registry & certified inspection records (`/ws/garageVerification.wsdl`). Called by `rest-service`, `orchestrator-service`, and gateway. |
| `graphql-service` | `8083` | GraphQL + `@BatchMapping` | — | Federated BFF for role dashboards & `vehicleHistory` with depth (8) & complexity (150) limits. Called via gateway. |
| `grpc-service` | `9090` (gRPC), `9091` (HTTP health) | gRPC / Protobuf | `grpc_db` | Durable inspection event stream (unary, server, client, and bidirectional streaming) with replay & dedup. Called by `rest-service` and `notification-service`. |
| `document-service` | `8085` | REST Multipart + HMAC URLs | `document_db` + `doc-data` volume | Magic-byte validated uploads (JPEG/PNG/WEBP/PDF), SHA-256 checksums, internal RBAC, time-limited HMAC signed downloads. Called via gateway. |
| `notification-service` | `8084` | REST + SSE + gRPC Client | `notification_db` | Subscribes to gRPC events, deduplicates per user/event, persists notifications, pushes live updates via single-use SSE stream tickets. Called by gateway, orchestrator, gRPC. |
| `orchestrator-service` | `8086` | REST + Resilience4j + Scheduler | `orchestrator_db` | Coordinates multi-step booking, garage onboarding (plus scheduled SOAP reconciliation), and report certification with retries, circuit breakers, timeouts, idempotency keys, and compensation. |
| `api-gateway` | `8080` | HTTP Reverse Proxy | — | Single entry point: RS256 JWT verification, CORS, `X-Correlation-Id`, auth rate limiting, `/api/internal/**` blocking, unbuffered SSE proxy, aggregated `/actuator/health`, `503` error handling. |
| `frontend` | `3000` (host) / `80` (container) | Angular 19 SPA on Nginx | — | Lazy-loaded Angular pages, reactive forms, light/dark theme, live slot picker, 13-point checklist, SVG analytics charts, SSE notification bell. |

### Why Each Protocol Was Chosen
- **REST/JSON (`rest-service`, `document-service`, `orchestrator-service`):** Standard resource modeling, HTTP status semantics, ETags (`If-Match`) for optimistic concurrency, multipart file upload, and OpenAPI/Swagger documentation.
- **SOAP/XML (`soap-service`):** Contract-first WSDL/XSD schema validation, strict typed enums, and structured SOAP Faults for regulatory garage accreditation and certified inspection records.
- **GraphQL (`graphql-service`):** Prevents over-fetching and N+1 waterfalls across dashboards via `@BatchMapping` while enforcing depth/complexity guards.
- **gRPC/Protobuf (`grpc-service`):** Strongly typed, low-latency event streaming (`PublishEvent`, `Subscribe`, `PublishEventStream`, `StreamEvents`) between `rest-service` and `notification-service`.
- **SSE (`notification-service`):** Lightweight unidirectional server-to-browser push over HTTP using single-use stream tickets (`EventSource` compatible without putting JWTs in URLs).

---

## 4. Tech Stack & Versions

- **Java:** 21 (`eclipse-temurin:21-jre-alpine`)
- **Spring Boot:** `4.2.0` (`spring-boot-starter-parent`) & **Spring Cloud:** `2026.0.0` (`spring-cloud-starter-gateway-server-webmvc`)
- **Frontend:** Angular `19.2` (standalone components, signals, reactive forms, SCSS), Nginx `stable-alpine`
- **Database & Migrations:** PostgreSQL `15-alpine`, Flyway (`flyway-database-postgresql`), Hibernate (`ddl-auto=validate`)
- **Resilience & PDF:** Resilience4j `2.2.0` (`circuitbreaker`, `retry`, `timelimiter`), OpenPDF `2.0.3`
- **Containerization:** Docker & Docker Compose v2 (BuildKit cache mounts)

---

## 5. Prerequisites

- **Required:** Docker, Docker Compose v2, Git
- **Optional (for running or building without Docker):** JDK 21, Maven 3.9+, Node.js 22+ & npm

On **Arch Linux**:
```bash
sudo pacman -S --needed docker docker-compose docker-buildx git jdk21-openjdk maven nodejs npm
sudo systemctl enable --now docker
sudo usermod -aG docker "$USER" && newgrp docker
```

---

## 6. Quick Start

```bash
git clone <repo-url> socProject-main
cd socProject-main
cp .env.example .env
docker compose up --build -d
docker compose ps
```

### Environment Variables (`.env`)
| Variable | Purpose | Default in `.env.example` |
|---|---|---|
| `FRONTEND_PORT` / `GATEWAY_PORT` | Host ports mapped to `frontend:80` and `api-gateway:8080` | `3000` / `8080` |
| `POSTGRES_USER` / `POSTGRES_PASSWORD` | PostgreSQL superuser used by `init-databases.sh` | `autoinspect_admin` / `change-me-postgres-admin-2026` |
| `*_DB_PASSWORD` | Per-service DB passwords (`REST`, `SOAP`, `NOTIFICATION`, `DOCUMENT`, `ORCHESTRATOR`, `GRPC`) | `change-me-*-db-2026` |
| `AUTOINSPECT_SOAP_API_KEY` | Shared `gv:ApiKey` header secret for `soap-service` | `change-me-soap-api-key-2026` |
| `AUTOINSPECT_INTERNAL_TOKEN` | Shared `X-Internal-Token` for `/api/internal/**` and gRPC | `change-me-internal-service-token-2026` |
| `AUTOINSPECT_DOC_SIGNING_SECRET` | HMAC-SHA256 secret for `document-service` signed URLs | `change-me-doc-hmac-signing-secret-2026` |
| `AUTOINSPECT_ADMIN_EMAIL` / `PASSWORD` | Bootstrapped `ADMIN` account credentials | `admin@autoinspect.tn` / `AdminChangeMe2026!` |
| `AUTOINSPECT_JWT_PRIVATE_KEY_PEM` / `PUBLIC_KEY_PEM` | Optional RS256 PEM keys (ephemeral in-memory keypair if empty) | *(empty)* |
| `AUTOINSPECT_SELLER_CONFIRMATION_REQUIRED` | Require seller confirmation before garage assignment | `false` |
| `AUTOINSPECT_CORS_ALLOWED_ORIGINS` | Allowed browser origins at `api-gateway` | `http://localhost:3000,http://127.0.0.1:3000` |
| `SPRING_PROFILES_ACTIVE` | Enables `DevDemoSeeder` when set to `dev` | `dev` |

### Access URLs & Reset
- **Frontend UI:** `http://localhost:3000`
- **API Gateway:** `http://localhost:8080` (or `http://localhost:$GATEWAY_PORT`)
- **Swagger UI / OpenAPI:** `http://localhost:8080/docs/ui` & `/api/docs/openapi`
- **GraphiQL:** `http://localhost:8080/graphiql`
- **SOAP WSDL:** `http://localhost:8080/ws/garageVerification.wsdl`
- **Stop & wipe volumes:** `docker compose down -v`

---

## 7. Demo Accounts & Guided Walkthrough

With `SPRING_PROFILES_ACTIVE=dev` (default in `.env.example`), `DevDemoSeeder` seeds 5 realistic listings (mix of clean and accidented vehicles with 3 photos each) and demo accounts:
- **Admin:** `admin@autoinspect.tn` / `AdminChangeMe2026!`
- **Buyer:** `buyer@autoinspect.tn` / `AutoInspect2026!`
- **Seller:** `seller@autoinspect.tn` / `AutoInspect2026!`
- **Garage:** `garage@autoinspect.tn` / `AutoInspect2026!` (pre-approved near Tunis with Mon–Sat 08:00–17:00 slots)

**Happy Path:**
1. **Browse as guest:** Open `http://localhost:3000/`, filter listings, open `/cars/1`, inspect characteristics, photos, and click **Call seller** directly without signing in.
2. **Book inspection as Buyer:** Click **Request a garage inspection** → redirected to `/login?returnUrl=/book?listingId=1` → sign in as `buyer@autoinspect.tn` → choose a verified garage & live slot → confirm → inspect timeline at `/dashboard/tickets/:id`.
3. **Complete inspection as Garage:** Sign in as `garage@autoinspect.tn` on `/dashboard/tickets` → **Schedule** → **Start inspection** → open **13-point checklist** (`/dashboard/inspection/:id`) → **Submit immutable report**.
4. **Sell a car as Seller:** Click **Sell your car** → sign in or register as `SELLER` (`/register?role=SELLER&returnUrl=/sell`) → complete the 4-step `/sell` wizard with photos.

---

## 8. Running Without Docker (Local Dev)

Start PostgreSQL with the 6 databases (`infra/postgres/init-databases.sh`), then launch services in separate terminals:
```bash
mvn -pl soap-service spring-boot:run
mvn -pl grpc-service spring-boot:run
mvn -pl rest-service spring-boot:run -Dspring-boot.run.profiles=dev
mvn -pl graphql-service spring-boot:run
mvn -pl notification-service spring-boot:run
mvn -pl document-service spring-boot:run
mvn -pl orchestrator-service spring-boot:run
mvn -pl api-gateway spring-boot:run
cd frontend && npm start   # runs ng serve --proxy-config proxy.conf.json on :4200
```

---

## 9. Testing

- **Backend unit & integration suite:** `mvn -B verify` (runs 37 tests across all 8 Java services using H2 PostgreSQL mode + Flyway validation + MockMvc/gRPC/GraphQL/SOAP integration harnesses).
- **End-to-end live stack smoke test:** `./scripts/smoke-test.sh` (or `BASE_URL=http://127.0.0.1:18080 ./scripts/smoke-test.sh`; PowerShell equivalent: `scripts/smoke-test.ps1`). Exercises gateway health, registration/login for all 4 roles, vehicle & listing creation, garage onboarding + SOAP approval, orchestrated booking, 13-category report + PDF download, document upload + HMAC signed download, notification persistence, SOAP WSDL, and GraphQL.

---

## 10. Security Overview

- **Asymmetric RS256 JWT + JWKS:** `rest-service` signs 15-minute access tokens and exposes `/.well-known/jwks.json`; `api-gateway` and downstream services verify signatures independently. Browser keeps the access token strictly in Angular signal memory (never `localStorage`).
- **Rotating Refresh Tokens:** 7-day opaque tokens hashed with SHA-256 in `rest_db`, issued in `HttpOnly; SameSite=Strict` cookies scoped to `/api/auth`, with reuse-detection family revocation.
- **Gateway & Internal Isolation:** `/api/internal/**` is denied externally at `api-gateway` and protected internally by constant-time `X-Internal-Token` (`x-internal-token` metadata on gRPC, `gv:ApiKey` on SOAP).
- **File & Stream Hardening:** `document-service` checks magic bytes (JPEG, PNG, WEBP, PDF), computes SHA-256, verifies ownership via `rest-service`, and signs downloads with expiring HMAC-SHA256 tokens. `notification-service` issues single-use 60s stream tickets for SSE.
- **Rate Limiting:** Per-account login lockout in `rest-service` and IP rate limiting on `/api/auth/**` at `api-gateway`.

---

## 11. API Reference Pointers

- OpenAPI summary: [docs/api/openapi.md](docs/api/openapi.md) | Live Swagger UI: `/docs/ui`
- SOAP XSD/WSDL: [docs/api/garage-verification.xsd](docs/api/garage-verification.xsd) | Live WSDL: `/ws/garageVerification.wsdl`
- GraphQL SDL: [docs/api/schema.graphqls](docs/api/schema.graphqls) | Live GraphiQL: `/graphiql`
- gRPC Protobuf: [docs/api/inspection_events.proto](docs/api/inspection_events.proto)

---

## 12. Troubleshooting

- **Port `8080` already in use:** Set `GATEWAY_PORT=18080` in `.env` and run `docker compose up -d`.
- **Docker permission denied:** Run `sudo usermod -aG docker "$USER" && newgrp docker`.
- **Maven offline / lock errors in restricted shells:** Pass `-Daether.syncContext.named.factory=noop` (and `-o` once dependencies are cached).
- **Unhealthy container:** Inspect startup logs with `docker compose logs <service> | tail -50`.
- **Tokens rejected after restarting `rest-service`:** Without `AUTOINSPECT_JWT_PRIVATE_KEY_PEM` and `AUTOINSPECT_JWT_PUBLIC_KEY_PEM` set in `.env`, `rest-service` generates a fresh RSA keypair on boot; refresh the browser or sign in again.

---

## 13. Project Structure

```text
.
├── api-gateway/           # Spring Cloud Gateway WebMVC, JWT, CORS, rate limit, aggregated health
├── rest-service/          # Core REST domain, auth/JWKS, bookings, 13-point reports, OpenPDF, analytics
├── soap-service/          # SOAP 1.1 garage verification & certified inspection registry
├── graphql-service/       # GraphQL BFF with @BatchMapping and depth/complexity limits
├── grpc-service/          # gRPC event stream server + PostgreSQL persistence + HTTP health (:9091)
├── notification-service/  # gRPC subscriber, persisted notifications, single-use ticket SSE
├── document-service/      # Magic-byte validated uploads, SHA-256, internal RBAC, HMAC signed downloads
├── orchestrator-service/  # Resilience4j workflows + scheduled SOAP/REST reconciliation
├── frontend/              # Angular 19 standalone SPA (SCSS, lazy routes, Nginx proxy)
├── proto/                 # Canonical inspection_events.proto
├── infra/postgres/        # Multi-database initialization script
├── k8s/                   # Kubernetes deployment & service manifests
├── scripts/               # up/down helpers & end-to-end smoke-test.sh / .ps1
└── docs/                  # Architecture, ERD, security, testing, course mapping, demo script, API specs
```

See [docs/](docs/) for detailed architecture, ERD, security, testing, course mapping, and demo documentation.
