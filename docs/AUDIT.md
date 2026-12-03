# AutoInspect — Stage 1 Baseline Audit

**Date:** 2026-12-03  
**Baseline Stack:** Spring Boot 4.2.0, Spring Cloud 2026.0.0, Java 21, Maven 3.10.0, Docker 29.10.1 / Compose 5.8.1

---

## 1. What Works (Verified by Running)

### Maven Build & Tests (`mvn -B verify` per module)
All five existing Maven modules compiled and passed their existing test suites:

| Module | Tests Run | Failures / Errors / Skipped | Result | Notes |
|---|---|---|---|---|
| `api-gateway` | 1 | 0 / 0 / 0 | PASS | Only `contextLoads()` |
| `rest-service` | 7 | 0 / 0 / 0 | PASS | `RestServiceApplicationTests` (4, mocks SOAP & gRPC), `GarageVerificationClientTests` (2), `InspectionTicketTest` (1) |
| `soap-service` | 4 | 0 / 0 / 0 | PASS | `GarageVerificationIntegrationTests` (2), `GarageVerificationSecretRequiredTests` (2) |
| `graphql-service` | 4 | 0 / 0 / 0 | PASS | `GraphqlServiceApplicationTests` (3, mocks `MarketplaceRestClient`), `MarketplaceRestClientTests` (1) |
| `grpc-service` | 9 | 0 / 0 / 0 | PASS | `InspectionEventsServiceTests` (8), `GrpcServiceApplicationTests` (1); Spring gRPC auto-registers `grpc.health.v1.Health` and `ServerReflection` |
| **Total** | **25** | **0 / 0 / 0** | **PASS** | — |

### Implemented Baseline Capabilities (Verified by Code Inspection & Tests)
- **REST (`rest-service`, 8081):** BCrypt account registration (`BUYER`, `SELLER`, `GARAGE`), admin bootstrap from env, H2 persistence (`ddl-auto=update`), vehicles (create + list), car listings (create + browse + list mine + status patch), purchase inquiries, garage application + admin pending list + approve/reject mirrored synchronously to SOAP, inspection packages (`BASIC`, `COMPREHENSIVE` seeded via `CatalogSeeder`), inspection booking creation/list/cancel + garage accept/reject with `findByIdForUpdate` pessimistic garage lock and overlap check, springdoc OpenAPI (`/api/docs/openapi`, `/api/docs/ui`), `ProblemDetail` for `DataIntegrityViolationException`.
- **SOAP (`soap-service`, 8082):** Contract-first `garage-verification.xsd` exposed as `/ws/garageVerification.wsdl`; `registerGarageVerification`, `updateGarageVerification`, `getGarageVerification`; shared-secret `<gv:ApiKey>` SOAP header checked in constant time (fail-closed if unconfigured); H2 JDBC tables `garage_verification` and `garage_verification_audit` via `schema.sql`.
- **GraphQL (`graphql-service`, 8083):** `schema.graphqls` with public queries (`cars`, `listings`, `listing`, `inspectionPackages`, `nearbyApprovedGarages`) and auth-forwarded queries/mutations (`myBookings`, `myInquiries`, `sellerInquiries`, `contactSeller`, `requestInspection`) delegating to REST; GraphiQL enabled.
- **gRPC (`grpc-service`, 9090):** `InspectionEvents` (`PublishEvent`, `Subscribe`) with validation, deduplication by `event_id`, bounded in-memory replay (last 1,000 events), and filter matching.
- **Frontend (`frontend`, 3000):** Vanilla HTML/CSS/JS behind nginx proxying `/api/`, `/graphql`, `/graphiql`, `/swagger-ui/`, `/actuator/` to `api-gateway:8080`.

---

## 2. What Is Broken or Deficient

1. **Docker Compose Build Bottleneck & Stall (Observed & Fixed in Stage 1):**
   - Running baseline `docker compose up --build -d` built 5 images (`frontend`, `rest-service`, `soap-service`, `graphql-service`, `grpc-service`), while `api-gateway` stalled for 30+ minutes (`1863s+`) at `RUN mvn -B -DskipTests package`.
   - Root cause: All 5 Java Dockerfiles ran `mvn -B -DskipTests package` simultaneously with no `.dockerignore`, no BuildKit `/root/.m2` cache mount, no separated `pom.xml` dependency layer, no Maven HTTP connection/request timeouts (`reuseConnections=false` needed to avoid hung keep-alive sockets), and unbounded JVM heap causing host swap exhaustion (`6.9 GiB / 7.5 GiB` swap used).
   - Host port note: Existing unrelated host container `helpdesk-backend` is bound to `127.0.0.1:8080`, which conflicts with `api-gateway` host port `8080:8080` unless stopped or overridden.
2. **Hollow API Gateway (`api-gateway`, 8080):**
   - `ApiGatewayApplication` is an empty Spring Boot stub with only 4 route definitions in `application.properties`.
   - Missing: JWT validation, public-route allow-list, role-based route authorization, correlation IDs, structured access logging, rate limiting, CORS policy, uniform JSON error body, aggregated downstream health, `/ws/**` / `/api/notifications/**` / `/api/documents/**` / `/api/orchestration/**` / `/docs/**` routes.
   - `docs/architecture.md` inaccurately claims the gateway already provides shared CORS and error shape.
3. **Authentication & Security:**
   - Uses HTTP Basic + `XSRF-TOKEN` cookie (`CookieCsrfTokenRepository.withHttpOnlyFalse()`), keeping Basic credentials in browser JS memory and re-sending on every request. No JWT (RS256/JWKS), no refresh tokens, no login rate limiting/lockout.
   - No internal service-to-service auth for REST internal endpoints or gRPC.
4. **Orchestration Is Not a Service:**
   - Cross-service calls (REST → SOAP, REST → gRPC) live inside `rest-service` (`GarageService`, `BookingService`) with no saga state persistence, no timeouts/circuit breakers (SOAP uses default `RestClient`), no idempotency keys, and no compensation or reconciliation.
5. **Persistence & Migrations:**
   - `rest-service` uses H2 file DB with `spring.jpa.hibernate.ddl-auto=update`.
   - `soap-service` uses H2 file DB with `schema.sql`.
   - Neither uses PostgreSQL or Flyway; no DB-level exclusion/partial unique constraint for double-booking or single active ticket assignment.
6. **Duplicated `.proto` Definition:**
   - `inspection_events.proto` is duplicated in `rest-service/src/main/proto/` and `grpc-service/src/main/proto/`.
7. **gRPC Durability & Healthcheck:**
   - `grpc-service` stores events only in memory (lost on restart), has no Docker `HEALTHCHECK`, and compose uses `condition: service_started`. `frontend` also lacks a Docker `HEALTHCHECK`.
8. **Incomplete REST CRUD & Domain:**
   - Vehicles: POST + GET only (no GET by id, PUT/PATCH, DELETE).
   - Listings: no PUT/DELETE or full status lifecycle validation.
   - Bookings/Tickets: no GET by id, no seller confirmation toggle, no `TicketAssignment`, no `IN_PROGRESS`/`COMPLETED` execution endpoints, no optimistic locking (`@Version`), no `ETag`/`If-Match`, no pagination.
   - Profiles: no `GET/PUT /api/users/me` or password change.
   - Missing domain capabilities: garage availability schedules & free-slot calculation, inspection report (13-category checklist, submit-once immutability, amendments, PDF), reviews/ratings, `AuditLog`, admin analytics, garage suspension/reactivation & request-more-documents.
9. **Incomplete SOAP & GraphQL:**
   - SOAP has 3 operations only, returns `IllegalArgumentException`/`SecurityException` rather than structured SOAP faults, and has no credential/certified-record/comparison operations.
   - GraphQL lacks dashboards (`buyerDashboard`, `sellerDashboard`, `garageDashboard`, `adminAnalytics`), `ticketDetail`, `vehicleInspectionHistory`, pagination/filtering, `@BatchMapping`/DataLoader (N+1 risk), query depth/complexity limits, and role checks.
10. **Frontend:**
    - Single 721-line `app.js` using HTTP Basic + CSRF; no ES module separation, no dark/light theme system, no live slot picker, no inspection checklist/report viewer/PDF download, no review form, no document upload/viewer, no live SSE notifications, minimal admin view (pending garages only).
11. **Missing Services & Repo Hygiene:**
    - `notification-service` (SSE + REST), `document-service` (multipart + magic-byte validation + signed URLs), and `orchestrator-service` (Saga) do not exist yet.
    - Missing root aggregator `pom.xml`, `.gitignore`, `.env.example`, `README.md`, `scripts/`, Postman/HTTP collection, `docs/COURSE_MAPPING.md`, `docs/DECISIONS.md`, `docs/erd.md`, `docs/security.md`, `docs/testing.md`, `docs/DEMO_SCRIPT.md`.

