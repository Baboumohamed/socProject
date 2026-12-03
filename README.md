# AutoInspect — Distributed Pre-Purchase Vehicle Inspection Platform

Multi-protocol SOC platform built with Spring Boot 4.2.0 (Java 21), PostgreSQL 15 + Flyway, RS256 JWT + JWKS, REST, SOAP, GraphQL, gRPC, SSE, and vanilla ES-module frontend.

## Services (10 Containers)
| Container | Port | Database | Purpose |
|---|---|---|---|
| `frontend` | `3000` (published) | — | Nginx static ES modules + reverse proxy |
| `api-gateway` | `8080` (published) | — | Spring Cloud Gateway, JWT, CORS, rate limit, `/actuator/health` |
| `rest-service` | `8081` | `rest_db` | Auth/JWKS, vehicles, listings, garages, bookings, 13-point reports, OpenPDF, reviews, analytics |
| `soap-service` | `8082` | `soap_db` | Garage verification registry & certified inspection records (`/ws/garageVerification.wsdl`) |
| `graphql-service` | `8083` | — | Federated BFF with `@BatchMapping` N+1 prevention & depth/complexity limits |
| `notification-service` | `8084` | `notification_db` | Persisted notifications, gRPC subscriber with dedup, single-use SSE stream |
| `document-service` | `8085` | `document_db` | Multipart upload, magic-byte check, SHA-256, internal RBAC, HMAC signed URLs |
| `orchestrator-service` | `8086` | `orchestrator_db` | Booking, garage onboarding (+ scheduler reconciliation), report completion with Resilience4j |
| `grpc-service` | `9090` / `9091` | `grpc_db` | Event stream (unary, server, client, bidi), DB persistence/replay, HTTP health `9091` |
| `postgres` | `5432` | 6 DBs | PostgreSQL 15 initialized via `infra/postgres/init-databases.sh` |

## Quick Start
```bash
cp .env.example .env
./scripts/up.sh
./scripts/smoke-test.sh
```
Open `http://localhost:3000` (API docs: `http://localhost:8080/docs/ui`, GraphiQL: `http://localhost:8080/graphiql`).

## Dev Demo Accounts (`SPRING_PROFILES_ACTIVE=dev`)
- Admin: `admin@autoinspect.tn` / `AdminChangeMe2026!`
- Buyer: `buyer@autoinspect.tn` / `AutoInspect2026!`
- Seller: `seller@autoinspect.tn` / `AutoInspect2026!`
- Garage: `garage@autoinspect.tn` / `AutoInspect2026!`

