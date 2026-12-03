# AutoInspect — Implementation Progress

## Stage 1 — Audit & Green Build (Completed)
- **Done:**
  - Read and audited all course docs (`Projet 3éme année ING GINF.md`, `TP REST.md`, `TP SOAP.md`, `TPGraphQL.md`, `prompt.md`, `docs/architecture.md`, `docker-compose.yml`, `k8s/autoinspect.yaml`) and all existing module sources/tests.
  - Verified `mvn -B verify` passes across all 5 baseline modules (`api-gateway`: 1, `rest-service`: 7, `soap-service`: 4, `graphql-service`: 4, `grpc-service`: 9; 25 tests total).
  - Diagnosed Docker Compose build stall on `api-gateway` (`1863s+` hang on Maven Central HTTP keep-alive connections under 5-way parallel build + host swap exhaustion).
  - Added `.dockerignore` and BuildKit `--mount=type=cache,target=/root/.m2` + separated `pom.xml` dependency prefetch + `MAVEN_OPTS="-Xmx384m"` + HTTP timeouts to all 5 Java Dockerfiles.
  - Wrote `docs/AUDIT.md` and `docs/DECISIONS.md`.
- **Remaining:** Stages 2–10 (Postgres/Flyway foundation, JWT security, REST CRUD/domain, Document & Notification services, SOAP/gRPC/GraphQL extensions, Orchestrator, Gateway, Frontend, final Docker/k8s/tests/docs).
- **Risks / Environment Notes:**
  - Existing unrelated host container `helpdesk-backend` occupies `127.0.0.1:8080`, which will conflict with `api-gateway` host port `8080:8080` unless `helpdesk-backend` is stopped or `GATEWAY_PORT` is overridden in `.env`.
  - Host has 7.5 GiB RAM (currently heavily utilized by existing containers and IDE); bounding `MAVEN_OPTS` and Docker build parallelism prevents swap thrashing.

## Stage 2 — Foundation (Completed)
- **Done:**
  - Added root `.gitignore`, `.env.example`, root aggregator `pom.xml`, and cross-platform `scripts/up.sh`, `scripts/down.sh`, `scripts/up.ps1`, `scripts/down.ps1`.
  - Unified `inspection_events.proto` into canonical `/proto/inspection_events.proto` and configured `protobuf-maven-plugin` in `rest-service` and `grpc-service` to compile from `${project.basedir}/../proto`.
  - Switched `rest-service` and `soap-service` from H2 + `ddl-auto=update` to PostgreSQL 15 + Flyway (`V1__baseline_schema.sql`, `V1__soap_baseline.sql`) and `ddl-auto=validate`.
  - Added `postgres` service + `infra/postgres/init-databases.sh` (one DB + role per service) and `pg-data` volume to `docker-compose.yml`, plus `HEALTHCHECK` on `frontend`.
- **Remaining:** Stages 3–10.
- **Risks:** `grpc-service` HTTP actuator health endpoint still needs to be added in Stage 6 for Docker `HEALTHCHECK` and gateway health aggregation.

## Stage 3 — Security Core (Completed)
- **Done:**
  - Replaced HTTP Basic + CSRF auth with asymmetric RS256 JWT (`JwtKeyProvider`, `JwtTokenService`, `/.well-known/jwks.json` in `rest-service`) + stateful SHA-256 rotating refresh tokens (`RefreshToken`, `RefreshTokenService` with reuse family revocation and HttpOnly SameSite=Strict cookie + JSON fallback).
  - Enforced RBAC, `InternalTokenFilter` (`X-Internal-Token`), and per-account login brute-force rate limiting in `rest-service`, plus JWT Resource Server validation, CORS, `X-Correlation-Id`, `/api/internal/**` blocking, unified JSON error writer, and auth IP rate limiting in `api-gateway`, and JWT Resource Server validation in `graphql-service`.
  - Updated `frontend/app.js` to use `/api/auth/login`, `/api/auth/refresh`, `/api/auth/logout` with access token kept strictly in memory (zero `localStorage` tokens).
  - Verified full `mvn -B verify` (`api-gateway`: 3, `rest-service`: 8, `soap-service`: 4, `graphql-service`: 4, `grpc-service`: 9; 28 tests passing).
- **Remaining:** Stages 4–10.
- **Risks:** Ephemeral auto-generated RSA keypair defaults if `AUTOINSPECT_JWT_PRIVATE_KEY_PEM` / `PUBLIC_KEY_PEM` are unset — add deterministic dev/compose key handling or JWKS fetch retry in compose startup (`Stage 10`).

Stage 4: DONE — completed VehicleController CRUD/images, GarageService/Controller availability+slots+admin transitions, BookingService/Controllers (slot locks, ETag/If-Match, seller confirmation, assign/start/complete), 13-category InspectionReport+ReportAmendment+OpenPDF, Review, AdminAnalytics, /api/internal/**, dev seeder; compiled clean; tests deferred to final verify.
Stage 5: DONE — added document-service (8085, document_db, magic-byte validation, SHA-256, volume storage, internal RBAC, HMAC signed URLs) and notification-service (8084, notification_db, gRPC subscriber with dedup, REST list/read, single-use SSE stream tickets) to POM & compose; compiled clean.
Stage 6: DONE — extended soap-service (verifyCredentials, history, certified inspections, SOAP faults, V2 migration), grpc-service (proto client+bidi streaming, grpc_db persistence/replay, internal token interceptor, HTTP actuator 9091 + Docker HEALTHCHECK), graphql-service (4 role dashboards, vehicleHistory, @BatchMapping N+1 elimination, depth=8/complexity=150 limits, extra mutations); compiled clean.
Stage 7: DONE — added orchestrator-service (8086, orchestrator_db, booking/garage-onboarding+reconciliation/report-completion workflows, Resilience4j CB/Retry/TimeLimiter, compensation, idempotency keys) to POM & compose; compiled clean.
Stage 8: DONE — completed api-gateway routes (notification-service+SSE X-Accel-Buffering:no, document-service, orchestrator-service, /docs/**), aggregated /actuator/health, 503 DownstreamUnavailableFilter, and routing tests; compiled clean.
Stage 9: DONE — split frontend/app.js into 8 ES modules (api, ui, notifications, buyer, seller, garage, admin, main) with dark/light theme, live slot picker, 13-category checklist + PDF download, document uploads, SSE bell, inline SVG analytics charts, in-memory token only; node --check passed.
Stage 10: DONE — completed 10-container docker-compose.yml, k8s/autoinspect.yaml, smoke-test.sh/.ps1, docs & docs/api/*; mvn verify passed 37/37 across 8 modules; all 10 Docker containers healthy and smoke-test.sh passed (gateway on GATEWAY_PORT=18080 due to pre-existing host port 8080 allocation).
Stage 11: DONE — rewrote frontend in Angular 19 (standalone, lazy routes, reactive forms, SSE bell, 13-point checklist, SVG analytics, multi-stage Dockerfile + SPA nginx) and wrote comprehensive README.md; ng build passed.
Stage 12: DONE — reworked to marketplace-first logic (/ marketplace, /cars/:id public detail, /sell 4-step wizard, /book listing-required, /forbidden, V4 migration + /api/public/listings/** + 5 seeded listings w/ 3 PNGs each + README update).
