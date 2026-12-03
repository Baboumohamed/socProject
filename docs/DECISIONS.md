# Architectural Decision Records (AutoInspect)

## ADR-001: Keep Garage-Centric Inspecting Entity (with Optional GarageMechanic Roster)
- **Context:** `prompt.md` mentions mechanics, while the baseline models `GARAGE` as the inspecting account and entity.
- **Decision:** Keep `GARAGE` as the verified inspecting actor/account; do not introduce a separate `MECHANIC` login role. Garages undergo admin + SOAP verification and execute inspections.
- **Consequences:** Simplifies RBAC and aligns with existing baseline code; SOAP operations verify garage credentials and certified inspection records directly.

## ADR-002: Optimize Java Dockerfiles with BuildKit Maven Cache Mount and Layer Separation
- **Context:** Running `docker compose up --build` stalled `api-gateway` for 30+ minutes due to 5 parallel Maven builds downloading Maven Central without cache sharing, unbounded JVM heap causing host swap exhaustion, and hung HTTP keep-alive sockets.
- **Decision:** Add `.dockerignore` per module, cap `MAVEN_OPTS="-Xmx384m"`, disable HTTP connection reuse with explicit connect/request timeouts during build, separate `COPY pom.xml .` + `dependency:go-offline` from `COPY src src` + `package`, and mount `--mount=type=cache,id=m2-repo,target=/root/.m2`.
- **Consequences:** All Java services share one BuildKit `/root/.m2` cache, code-only edits skip dependency resolution, and stalled HTTP sockets fail fast instead of hanging indefinitely.

## ADR-003: Root Aggregator POM, Shared `/proto`, and PostgreSQL + Flyway Per Service
- **Context:** Each module previously had an independent Maven POM, duplicated `inspection_events.proto`, and used H2 with `ddl-auto=update`.
- **Decision:** Add a root aggregator `pom.xml` (keeping `spring-boot-starter-parent:4.2.0` per module so standalone builds remain valid), move the canonical `.proto` to `/proto` at repo root, and adopt PostgreSQL 15 (one database & role per service) with Flyway migrations and `ddl-auto=validate`.
- **Consequences:** `mvn -B verify` builds and tests all services in one command; schema changes are versioned and validated against JPA entities; H2 remains test-only (PostgreSQL mode) alongside Testcontainers.

## ADR-004: Stateless RS256 JWT + Rotating Refresh Token (Replacing HTTP Basic + CSRF)
- **Context:** The baseline used HTTP Basic + `XSRF-TOKEN` cookie, keeping raw passwords/Basic headers in browser memory.
- **Decision:** Issue short-lived (15 min) RS256 JWTs signed by `rest-service` (JWKS at `/api/auth/.well-known/jwks.json`) and 7-day rotating opaque refresh tokens stored hashed in PostgreSQL (`HttpOnly; SameSite=Strict` cookie scoped to `/api/auth` for browsers, optional JSON token for CLI/tests). Remove HTTP Basic and CSRF cookie flow.
- **Consequences:** Both `api-gateway` and downstream services verify JWTs independently via JWKS; no credentials or tokens are stored in `localStorage`; refresh token reuse revokes the entire token family.



## ADR-005: Angular 19 Standalone SPA with Role-Dispatched Dashboard Routes
- **Context:** Replacing the vanilla ES-module frontend while preserving exact URLs (`/dashboard/tickets` for Buyer & Garage; `/dashboard/vehicles` for Buyer & Seller) and keeping access tokens strictly in memory.
- **Decision:** Use Angular 19 standalone lazy routes with signal-based `AuthService` (in-memory token + HttpOnly cookie refresh interceptor), `SseService` (single-use stream ticket + exponential backoff), and role-dispatching wrapper components where two roles share a dashboard path.
- **Consequences:** Zero `localStorage` tokens, full TypeScript strict checking, and multi-stage `node:22-alpine` -> `nginx:stable-alpine` container build with SPA fallback.

## ADR-006: Public Marketplace-First Routing & Listing Image Volume in rest-service
- **Context:** Marketplace browsing (`/`), `/cars/:id` detail, and seller contact must work without authentication, while `/sell`, `/book`, and `/dashboard/**` remain protected.
- **Decision:** Add `/api/public/listings/**` (`permitAll` at gateway & `rest-service`), store 1–8 magic-byte-validated JPEG/PNG/WebP photos per listing in `rest-service` (`listing_images` + disk dir), keep `/api/listings` response backward-compatible, and mount `CarsPage` at `/` with `/cars` redirecting to `/`.
- **Consequences:** Guests browse cars, galleries, and seller contact with zero auth; existing REST security tests remain intact.
