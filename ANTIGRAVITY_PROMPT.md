# ANTIGRAVITY MISSION — FINISH, HARDEN AND EXTEND "AUTOINSPECT" TO A DELIVERABLE 6-SERVICE SOC PROJECT

You are a principal software architect and senior full-stack/distributed-systems engineer taking over a **partially built** Service Oriented Computing (SOC) university project (ENICarthage, 3rd year ING GINF, 2026-2027). Another AI agent (in VS Code) built the current baseline. Your job:

1. **Audit** the baseline honestly (do not trust its docs; trust the code and a real build).
2. **Fix** everything broken, fake, half-wired or insecure.
3. **Finish** every unfinished workflow, screen and document.
4. **Add two new services** so the platform has **six real services** (see Part 3).
5. **Deliver a project that builds, starts with one command, passes its tests, and is demo-ready.**

You have a working environment: **actually run** `mvn verify`, `docker compose up --build`, and the smoke tests. A feature is "done" only when you have run it and seen it work. Never claim something works from reading code alone.

Work autonomously. Do not stop to ask questions unless a decision is flagged **[ASK]** below. For everything else, decide, record the decision in `docs/DECISIONS.md` (ADR style, 3–6 lines each), and keep going.

---

## 0. FILES IN THE WORKSPACE (read these first, in this order)

| File | Why it matters |
|---|---|
| `Projet 3ème année ING GINF.md` | **Official course brief. Highest priority.** Mandatory: ≥4 distinct services (SOAP, REST, GraphQL, gRPC), an orchestration service modelling a business process (Partie A), an API Gateway, a single web client going through the gateway, one Docker container + Dockerfile per microservice, technical docs (OpenAPI, WSDL, SDL, `.proto`). Students *may* add services/complexity. |
| `TP REST.md`, `TP SOAP.md`, `TPGraphQL.md` | Reference implementations / expected technical style for each protocol. Re-read them and verify our services follow them (CRUD resources, JAXB/WSDL contract-first, schema + queries + mutations + GraphiQL). |
| `prompt.md` | AutoInspect domain specification (actors, workflow, security, UI). Business-domain source of truth. |
| `docs/architecture.md` | The previous agent's architecture notes. **Treat as claims to verify, not facts.** |
| `docker-compose.yml`, `k8s/autoinspect.yaml` | Current deployment. |

**Theme note.** The course brief's *example* theme is Smart Healthcare; the team chose **AutoInspect** (vehicle inspection marketplace). The brief's service list is explicitly "an example you *can* implement". Keep AutoInspect, but in `docs/COURSE_MAPPING.md` provide a table mapping each brief requirement (SOAP certified data, REST CRUD portal, GraphQL dashboard, gRPC realtime, orchestrated workflow, gateway, Docker, docs) to its AutoInspect equivalent, so a grader can check compliance at a glance.

---

## 1. WHAT EXISTS TODAY (verified by inspection — confirm, then fix)

Stack: Spring Boot **4.2.0**, Java 21, Maven wrappers per module. Modules: `api-gateway` (8080), `rest-service` (8081), `soap-service` (8082), `graphql-service` (8083), `grpc-service` (9090), `frontend` (vanilla HTML/JS/CSS behind nginx, port 3000).

**Present:** BCrypt accounts with roles BUYER/SELLER/GARAGE/ADMIN; vehicles; listings; purchase inquiries; garage application + admin approval mirrored to SOAP; inspection packages; inspection bookings with garage accept/reject and overlap check; SOAP garage-verification with shared API key and audit table; GraphQL marketplace queries delegating to REST; gRPC `InspectionEvents` (Publish + server-streaming Subscribe, in-memory); springdoc OpenAPI; Dockerfiles; compose; k8s manifest; ~2.7k lines of Java, ~1.2k lines of frontend.

**Gaps and defects I found — you must resolve every one:**

1. **API Gateway is hollow.** `ApiGatewayApplication` is the generated stub; there are only route properties. No JWT/auth validation, no authorization rules, no rate limiting, no request logging/correlation IDs, no unified error JSON, no CORS policy, no aggregated health, no OpenAPI/Swagger aggregation. Docs claim otherwise.
2. **Authentication is HTTP Basic + CSRF cookie,** credentials kept in browser memory and re-sent on every call. Not acceptable for a gateway architecture. Replace with **JWT** (see Part 2.1).
3. **Orchestration is not a service.** It is a few calls inside `rest-service` (`BookingService`, `GarageService`). The course brief's Partie A requires an orchestration/integrator service modelling a business process. Extract it into its own deployable module with real failure handling.
4. **Persistence is H2 file DB with `ddl-auto=update`.** Replace with PostgreSQL + Flyway migrations, one database per service (schema ownership; no cross-DB FKs).
5. **Entities documented but not implemented:** `Notification`, `AuditLog` (admin actions are not audited), availability schedules, appointments/time slots, verification documents, vehicle images.
6. **REST is not full CRUD.** Vehicles have only POST+GET; bookings have create/list/cancel only; no profile endpoints (`GET/PUT /api/users/me`); no PUT/PATCH/DELETE where a resource would reasonably have them. The REST TP expects complete CRUD with proper status codes, validation and error bodies.
7. **Admin experience is minimal** (only a pending-garage queue exists). The master prompt requires a real admin dashboard with analytics from real DB data.
8. **gRPC service has no healthcheck, no persistence/replay, no auth between services,** and the frontend has no healthcheck. Compose `depends_on` for grpc is `service_started` only.
9. **GraphQL** exposes only list/lookup queries plus two mutations; no dashboards, no nested aggregated ticket view, no DataLoader/batching (N+1 risk since it calls REST), no auth-aware dashboard queries.
10. **Frontend** is one 721-line `app.js` with no modular structure, and likely has actions not wired to real endpoints. Audit every button.
11. **Tests:** only a handful (garage client, ticket test, SOAP integration, gRPC service, REST client). No coverage of authz matrix, booking state machine, overlaps, security.
12. **Repo hygiene:** `prompt.md` and the course MD files live at the repo root (fine, keep), but there is no `README.md`, no `.env.example`, no root `.gitignore`, no one-command run script, no Postman/HTTP collection.
13. **Build verification:** Spring Boot 4.2.0 and the `spring-boot-starter-grpc-*` starters are new. **First action: run a full build of every module.** If something fails to resolve or compile, fix it with the *smallest* change (prefer pinning a compatible version over rewriting). Do not downgrade the whole platform unless unavoidable, and document why.

---

## 2. SCOPE DECISIONS

The previous agent added a "scope amendment" to its copy of `prompt.md` removing payments, diagnostic reports and reviews. The original `prompt.md` supplied by the user does **not** contain that amendment. Resolve like this (these are the defaults — apply them without asking):

- **Payments/escrow: OUT of scope.** Do not build them. Show prices, but no payment flow.
- **Inspection report: IN scope, in a deliberately lean form.** An inspection platform that never delivers an inspection result is not coherent, and the Document service (Part 3) needs a real artifact to protect. Implement: structured checklist (the 13 categories from `prompt.md` Phase 2C, each with GOOD/WARNING/CRITICAL/NOT_INSPECTED + observations), overall verdict, submit-once immutability, buyer/seller read access per privacy rule, PDF export generated server-side and stored via the Document service. Amendments only through an auditable `ReportAmendment` record (original never overwritten).
- **Reviews/ratings: IN scope, minimal.** One 1–5 rating + comment per COMPLETED ticket by its buyer, rejected otherwise (master-prompt rule 8). Feeds garage average rating in analytics.
- **Individual mechanics: keep the existing garage-centric model** (a GARAGE account performs inspections). Do **not** add a MECHANIC role unless it comes for free. Document in `DECISIONS.md` that the garage is the inspecting entity. (If you believe the course grader will expect mechanics, add a lightweight `GarageMechanic` roster owned by the garage, nothing more.)
- **[ASK] only if** you find the course TPs *require* something that contradicts the above. Otherwise do not ask.

---

## 3. TARGET ARCHITECTURE — SIX SERVICES + 3 INFRASTRUCTURE COMPONENTS

**The six functional services** (each: own module, own Dockerfile, own container, own data ownership, own healthcheck, own tests, own docs):

| # | Service | Protocol | Port | Owns |
|---|---|---|---|---|
| 1 | `rest-service` | **REST** (JSON, OpenAPI) | 8081 | users/auth, profiles, vehicles, listings, inquiries, garages, packages, bookings/tickets, appointments, availability, reports, reviews, audit log |
| 2 | `soap-service` | **SOAP** (WSDL, contract-first XSD) | 8082 | garage verification records, **mechanic/garage credential verification**, certified inspection records, formal verification history |
| 3 | `graphql-service` | **GraphQL** (SDL) | 8083 | read-model/dashboard queries; no data of its own |
| 4 | `grpc-service` | **gRPC** (`.proto`) | 9090 | inspection/assignment event bus, streaming |
| 5 | `notification-service` **(NEW)** | **SSE (Server-Sent Events) + REST** | 8084 | notification persistence, delivery state, live push to browser |
| 6 | `document-service` **(NEW)** | **REST multipart + signed download** | 8085 | private file storage, file metadata, access control for files |

**Infrastructure components (not counted among the six, but mandatory):**

- `api-gateway` (8080) — single entry point for the browser.
- `orchestrator-service` **(NEW, extracted from REST)** (8086) — business-process integrator required by course Partie A.
- `frontend` (nginx, 3000) — web client, talks **only** to the gateway.
- `postgres` — one container, one database + role per service (`rest_db`, `soap_db`, `notification_db`, `document_db`, `orchestrator_db`). Init script creates them. Named volume.

### 3.1 NEW SERVICE 5 — `notification-service` (SSE + REST)

**Why it exists (business justification, put in docs):** gRPC is the right protocol for service-to-service events but browsers cannot consume native gRPC streams. This service is the bridge: it subscribes to the gRPC event stream, persists notifications, and pushes them to logged-in users in real time. This gives the web client genuine live updates (ticket accepted, scheduled, report ready, garage approved) and fills the missing `Notification` entity.

Requirements:
- Spring Boot module with its own Postgres schema (Flyway). Entity `Notification(id, recipientUserId, type, title, body, ticketId?, createdAt, readAt?)`.
- On startup, opens a **gRPC client stream** to `grpc-service.Subscribe` with automatic reconnect + exponential backoff and last-event-id resume (add `last_event_id` / replay support to the proto — see 3.4). Maps each `InspectionEvent` to recipient(s) (buyer, seller, garage owner of the ticket) and stores + pushes.
- REST: `GET /api/notifications` (paged, own only), `GET /api/notifications/unread-count`, `PATCH /api/notifications/{id}/read`, `POST /api/notifications/read-all`.
- **Live push endpoint:** `GET /api/notifications/stream` using `SseEmitter`, authenticated via JWT. Because the browser `EventSource` cannot set an `Authorization` header, use one of: (a) `fetch()`-based streaming reader in the frontend, or (b) a short-lived single-use stream ticket (`POST /api/notifications/stream-ticket` → `?ticket=`). Pick (b) or (a), implement it fully, and document it. Heartbeat comment every 25 s; clean up emitters on disconnect/timeout.
- Must work **through the API Gateway** (disable response buffering for this route in gateway and nginx: `proxy_buffering off`, long read timeout).
- Idempotency: ignore an `event_id` already processed (unique constraint).
- Tests: event→notification mapping, authz (user A cannot read user B's notifications), unread count, SSE emits to the right user only, idempotent duplicate event.

### 3.2 NEW SERVICE 6 — `document-service` (REST multipart + signed URLs)

**Why it exists:** the master prompt requires vehicle photos, garage legal documents, ID/professional documents, report photos and report PDFs, with the rule *"never expose sensitive verification documents publicly"*. The baseline has no upload at all. A dedicated service keeps binary data and its access rules out of the transactional services.

Requirements:
- `POST /api/documents` (multipart): fields `file`, `purpose` (`VEHICLE_PHOTO`, `GARAGE_LEGAL_DOC`, `GARAGE_PHOTO`, `REPORT_PHOTO`, `REPORT_PDF`, `ID_DOCUMENT`), `ownerRef` (e.g. `vehicle:123`, `garage:7`, `ticket:55`). Returns metadata only (`id`, `fileName`, `contentType`, `size`, `sha256`, `purpose`, `ownerRef`, `createdAt`).
- **Secure upload validation:** size limits per purpose; allow-list of MIME types **verified by magic bytes** (not the client header, not the extension); reject double extensions; random storage filename (never user-supplied path — prevent path traversal); store on a Docker named volume outside any web root; SHA-256 recorded; configurable max per-owner quota.
- `GET /api/documents/{id}/meta`, `GET /api/documents/by-owner?ownerRef=`, `DELETE /api/documents/{id}`.
- **Authorization matrix** (enforced in the service, not just the gateway): vehicle photos → owner + users with an active ticket on that vehicle; garage legal/ID docs → the uploading garage + ADMIN only, **never** public; report photos/PDF → buyer/seller of that ticket + the garage + ADMIN. Ownership checks call REST internally (service-to-service credential) and cache briefly.
- **Download:** `POST /api/documents/{id}/download-url` returns a signed, expiring (≤ 5 min) URL token (HMAC); `GET /api/documents/download/{token}` streams the file with `Content-Disposition`, `X-Content-Type-Options: nosniff`, correct `Content-Type`. Public GET only for the public vehicle-photo purpose attached to an *active listing*.
- Wire in: REST vehicle/listing and garage application flows reference document IDs; SOAP verification record stores the IDs of the documents the admin reviewed; the report PDF is stored here.
- Tests: MIME spoofing rejected (rename `.exe` to `.jpg`), oversize rejected, path traversal name neutralized, unauthorized download denied, expired signed URL denied, admin can access garage legal doc, stranger cannot.

### 3.3 `orchestrator-service` (extracted integrator — Partie A)

Implement the booking process as an explicit **saga** with persisted state (`orchestrator_db`: `process_instance`, `process_step`, with status, attempts, last error, timestamps, correlation ID):

**Workflow A — "Inspection booking orchestration"** (triggered by REST on booking creation, or the frontend calls orchestrator via gateway `POST /api/orchestration/bookings`):
1. Validate request + ticket via REST.
2. **SOAP**: check garage is `APPROVED` (fail closed).
3. **REST**: check garage availability / no overlapping active appointment; reserve the slot (transactional lock already in REST — reuse, do not duplicate the rule).
4. **REST**: create/advance the ticket and `TicketAssignment` (one active assignment per ticket — DB partial unique index).
5. **gRPC**: publish `TICKET_ASSIGNED` event.
6. **GraphQL**: nothing is called; instead the consolidated booking view becomes available via the GraphQL `ticketDetail` query.
7. If any step after reservation fails → **compensate** (release slot, revert ticket to `PENDING_ASSIGNMENT`, publish `ASSIGNMENT_FAILED`), mark process `COMPENSATED`.

**Workflow B — "Garage onboarding orchestration"**: REST application → SOAP register verification (with document IDs from document-service) → admin decision via REST → SOAP status update → gRPC `GARAGE_APPROVED/REJECTED` → notification. On SOAP failure the REST status must not silently diverge: use a pending/`SYNC_FAILED` marker plus a **reconciliation job** that retries.

**Workflow C — "Report completion"**: garage submits report (REST) → certified record registered in SOAP → PDF generated + stored in document-service → ticket → `COMPLETED` → gRPC event → notification to buyer/seller.

Use Resilience4j (or Spring's built-ins): **timeouts on every outbound call (≤ 3 s), bounded retries with backoff for idempotent calls only, circuit breaker per downstream, idempotency key** (`X-Idempotency-Key`) so a retried POST cannot create two tickets. Expose `GET /api/orchestration/processes/{id}` so the UI can show saga progress. **An unapproved garage must never receive an executable assignment — prove it with a test that simulates SOAP returning PENDING, REJECTED, and being unreachable.**

### 3.4 Changes to the existing four services

**SOAP (contract-first, follow `TP SOAP.md`):** keep `garageVerification.wsdl`; **add operations** with proper XSD types and SOAP faults: `verifyGarageCredentials`, `getGarageApprovalStatus`, `getVerificationHistory`, `registerCertifiedInspectionRecord`, `getCertifiedInspectionRecord`, `compareVerificationLevels` (or equivalent per TP style). Keep the API-key header check (fail closed if key missing). Move from H2 to Postgres. Add WS-level tests with a real SOAP client (Spring WS test or generated JAXB client) including fault cases.

**gRPC:** extend `inspection_events.proto` (keep package/versioning, **single source of truth**: one canonical `.proto` file in `/proto` at repo root, copied/referenced by each module at build time — currently the file is duplicated in `rest-service` and `grpc-service`; unify it). Add `event_type` enum, `last_event_id`/replay on Subscribe, `ticket_id`/`garage_id`/`buyer_id`/`seller_id`, payload map for extras. Add a **bidirectional or client-streaming RPC that is genuinely useful** (e.g. `StreamAvailability` — garages push availability/online updates). Persist the last N events in Postgres or at least a bounded durable log so a restart does not lose events (document the chosen guarantee: at-least-once with dedup by `event_id`). Add gRPC health service (`grpc.health.v1`) and a Docker healthcheck. Internal-only: not exposed on the host in compose, protected by an internal shared token (metadata interceptor).

**GraphQL (follow `TPGraphQL.md`):** extend `schema.graphqls` with: `buyerDashboard`, `sellerDashboard`, `garageDashboard`, `adminAnalytics`, `ticketDetail(id)` (nested: vehicle, package, garage, appointment, assignment, report summary, review, document refs), `vehicleInspectionHistory(vehicleId)`, filtering/pagination args, and mutations (`requestInspection`, `cancelBooking`, `submitReview`, `acceptBooking`, `rejectBooking`). Fix N+1: use `@BatchMapping`/DataLoader and ask REST for batch endpoints (`GET /api/internal/...?ids=`) rather than per-item calls; add query depth/complexity limits and disable introspection in non-dev profile. Forward the caller's JWT; role-based `@PreAuthorize`-style checks per field/query. Keep GraphiQL on in dev only.

**REST (follow `TP REST.md`):** complete CRUD (see list in Part 4). Add Flyway, DTO validation (`@Valid`, Jakarta constraints), `ProblemDetail` error responses via the existing `ApiExceptionHandler`, pagination (`page`,`size`,`sort`) on every list, proper status codes (201 + `Location`, 204, 400, 401, 403, 404, 409, 422), optimistic locking (`@Version`) on ticket/appointment, and **ETag/If-Match** on at least tickets. OpenAPI must describe security scheme, schemas and examples; export the generated spec to `docs/api/openapi.yaml` during build.

---

## 4. REQUIRED FUNCTIONALITY CHECKLIST (REST domain)

Implement or complete — each with tests:

- **Auth:** `POST /api/auth/register` (BUYER/SELLER/GARAGE only), `POST /api/auth/login` → JWT access token (15 min) + refresh token (7 days, rotating, stored hashed, revocable), `POST /api/auth/refresh`, `POST /api/auth/logout`, `GET/PUT /api/users/me`, change password. Login rate limiting / lockout after N failures.
- **Vehicles:** full CRUD (owner only), photos via document-service, VIN/registration validation (VIN 17 chars, no I/O/Q), private fields never in public DTOs.
- **Listings & inquiries:** existing flows + update/delete, status transitions validated.
- **Garages:** application with working hours, services, equipment, documents; admin queue **PENDING → UNDER_REVIEW → APPROVED | REJECTED**, plus **SUSPENDED/REACTIVATED**, "request more documents" action, verification history view.
- **Availability & appointments:** garage weekly schedule + exceptions; endpoint returning free slots for a package duration; **overlap prevention enforced both in the transaction (pessimistic lock on garage) and by a DB exclusion/unique guard**; concurrency test with two simultaneous bookings for the same slot — exactly one must win.
- **Ticket state machine** (`CREATED → PENDING_SELLER_CONFIRMATION → PENDING_ASSIGNMENT → ASSIGNED → ACCEPTED → SCHEDULED → IN_PROGRESS → COMPLETED`, with `CANCELLED`/`REJECTED` from allowed states only): central `TicketStateMachine` class, one allowed-transitions table, unit-tested exhaustively (valid and invalid pairs). Seller-confirmation step toggled by config `autoinspect.booking.seller-confirmation-required` and per-booking scenario (e.g., required when inspecting a marketplace listing, not when the buyer inspects their own vehicle).
- **Garage execution:** start inspection, fill 13-category checklist (autosave draft), submit final report (immutable afterwards — enforce in service **and** with a DB trigger or `updatable=false`), amendment flow, PDF generation.
- **Reviews:** only the buyer, only after COMPLETED, once per ticket.
- **Audit log:** append-only `audit_log` for every admin action and every state transition (who, what, before/after, timestamp, IP, correlation id). Admin screen with filter + export CSV.
- **Admin analytics endpoint** (real SQL aggregates, no hardcoded numbers): users by role, mechanics/garages by status, tickets by status, completed/cancelled, monthly bookings (last 12 months), average rating, inspections by location, SOAP/gRPC health snapshot.
- **Seed data:** one Flyway repeatable migration or a `dev` profile seeder, clearly labelled DEMO, creating: 1 admin, 2 buyers, 2 sellers, 3 garages (approved/pending/rejected), packages, vehicles, listings, and tickets in several states. Credentials documented in README (dev only). Nothing seeded in the `prod` profile except the bootstrap admin from env.

---

## 5. SECURITY (non-negotiable)

- **JWT RS256** signed by REST (key pair from env/secret; JWKS at `/api/auth/.well-known/jwks.json`), validated **by the gateway** (reject early) **and again by every service** (defense in depth — never trust forwarded identity headers from outside the Docker network). Claims: `sub`, `role`, `email`, `jti`, `exp`.
- **Service-to-service auth:** internal token or mTLS-lite (shared secret header) for REST↔SOAP↔orchestrator↔document↔notification↔gRPC. Internal endpoints (`/api/internal/**`, orchestration callbacks) unreachable from the gateway's public routes.
- Backend RBAC with method security on every endpoint; an authorization test matrix (role × endpoint → expected 200/401/403) generated or table-driven, covering IDOR (buyer A reading buyer B's ticket, seller editing a submitted report, buyer trying role escalation by tampering with a body/param).
- Registration cannot create ADMIN; bootstrap admin from env only; passwords BCrypt (strength ≥ 10), password policy.
- CORS: allow only the configured frontend origin(s) at the gateway; none elsewhere. Security headers (CSP, `X-Content-Type-Options`, `Referrer-Policy`, `X-Frame-Options`) at nginx and gateway.
- Rate limiting at the gateway (per IP and per user for `/api/auth/*`); request size limits; input validation everywhere; no stack traces in responses; parameterized queries only.
- Remove the CSRF cookie flow since auth becomes bearer-token based (document why), **or** keep it only if you still use cookies — choose one coherent model and document it.
- **Secrets:** nothing hardcoded; `.env.example` lists every variable; compose fails fast with a clear message if a required secret is empty (`${VAR:?message}`); `.env` is git-ignored.
- The frontend keeps tokens in memory + refresh via `HttpOnly; Secure; SameSite=Strict` cookie, or in memory only with silent refresh — pick one, document it. Never `localStorage` for the access token.

---

## 6. API GATEWAY (finish it — Spring Cloud Gateway Server WebMVC or WebFlux, your call; document it)

Routes: `/api/auth/**`, `/api/**` → REST; `/api/notifications/**` → notification (streaming-safe); `/api/documents/**` → document (multipart size limit, timeouts); `/api/orchestration/**` → orchestrator; `/graphql`, `/graphiql` → GraphQL; `/ws/**` → SOAP (WSDL + endpoint); docs aggregation: `/docs/rest`, `/docs/soap`, `/docs/graphql`, `/docs/grpc` (a static page linking to each contract).
Cross-cutting filters (small, no business logic): JWT validation, public-route allow-list, role-prefix authorization (`/api/admin/**` → ADMIN), correlation-ID generation/propagation, structured access log, rate limit, CORS, uniform JSON error body `{timestamp,status,code,message,path,correlationId}`, per-route timeouts, `/actuator/health` aggregating downstream health. Add gateway tests (WireMock or MockWebServer): unauthenticated → 401, wrong role → 403, downstream down → 503 with uniform body, correlation ID present.

---

## 7. FRONTEND (finish the client — no fake buttons)

Keep the framework-free approach (no build step required) **but restructure** `app.js` into ES modules (`api/`, `auth/`, `views/`, `components/`) and one CSS design system with tokens (colors, spacing, type scale, radii, shadows), dark/light respecting `prefers-color-scheme`. Premium automotive look: strong typography, card system, status badges (one color per ticket status), skeleton loaders, empty states, error toasts, accessible forms (labels, `aria-live`, focus states, keyboard nav), fully responsive (mobile first).

Screens (every one wired to real endpoints, with loading/empty/error states):
- **Public:** landing (value proposition: *inspect before you buy*), how it works, packages, find a garage (map or distance list), about, contact, login, register (role choice), car marketplace.
- **Buyer:** dashboard (booking progress stepper, upcoming inspection, reports), request-inspection wizard (vehicle → package → garage → slot with live free-slot picker → confirm), ticket detail with timeline + saga progress, report viewer + PDF download, review form, history, notifications bell with live SSE badge, profile.
- **Seller:** vehicles CRUD with photo upload, listings, inquiries, seller-confirmation queue, scheduled inspections, report access per privacy rule.
- **Garage:** verification status banner, application/edit with documents, assigned + available tickets, accept/reject, calendar/availability editor, inspection execution form (13 categories, autosave, photos), submit report, ratings.
- **Admin:** sidebar layout; analytics dashboard with real charts (inline SVG or a CDN-free tiny chart helper); garage queue with document viewer (via signed URLs), approve/reject/request-docs/suspend; users table with filter/search/suspend; tickets, reports, reviews, audit log, system health page (status of all 6 services + gateway + orchestrator).
Frontend must call **only** the gateway origin. Build the nginx config with SPA fallback, gzip, caching headers, SSE-friendly proxy settings.

---

## 8. DOCKER & DEPLOYMENT

- One `Dockerfile` per module (multi-stage, non-root user, `HEALTHCHECK`, `.dockerignore`). Add Dockerfiles for `notification-service`, `document-service`, `orchestrator-service`. Add healthchecks to `grpc-service` (grpc-health-probe or an actuator HTTP port) and `frontend`.
- `docker-compose.yml`: add `postgres` (healthcheck, named volume, init SQL), all services with `depends_on: condition: service_healthy`, named volumes (`pg-data`, `document-data`), an internal network; only `frontend:3000` and `api-gateway:8080` published to the host. `docker-compose.dev.yml` override exposes service ports for debugging.
- `.env.example` + `scripts/` with `up.sh`/`up.ps1`, `down.sh`, `smoke-test.sh` (+ `.ps1`) so the demo is one command on Windows or Linux.
- Update `k8s/autoinspect.yaml` (or split into per-service files) to include the three new components, Postgres StatefulSet/PVC, Secrets, readiness/liveness probes. If you cannot test k8s, say so explicitly in the README rather than claiming it works.
- Maven: add a **root aggregator `pom.xml`** (or a simple `build-all` script) so `mvn verify` from the root builds and tests every module; share dependency versions via a parent/BOM if it reduces drift.

---

## 9. TESTING (required; run them)

Per-service unit + integration tests (Testcontainers Postgres where DB behaviour matters; otherwise H2 only for pure unit tests). Mandatory scenarios:

1. Pending / under-review / rejected / suspended garage **cannot** accept or host an inspection (REST + orchestrator + SOAP fail-closed).
2. Overlapping appointment rejected; **concurrent double-booking test**: exactly one succeeds.
3. A ticket cannot have two active assignments (DB constraint + service).
4. Submitted report cannot be modified; amendment path creates audit record and preserves original.
5. Authorization matrix (see §5) incl. IDOR and role-escalation attempts.
6. Cancelled ticket cannot be started; invalid state transitions all rejected (table-driven).
7. Review only after COMPLETED, only by that buyer, only once.
8. SOAP operations incl. fault cases; GraphQL queries/mutations incl. unauthorized and batching (assert number of REST calls); gRPC publish/subscribe/replay/dedup; SSE delivery isolation; document upload/download security.
9. Orchestrator saga: happy path, SOAP unreachable, SOAP says PENDING, gRPC down after reservation (compensation runs), duplicate idempotency key returns the same result.
10. **End-to-end smoke test** (`scripts/smoke-test.*`) against the running compose stack through the gateway: register buyer/seller/garage → admin approves garage → seller lists car → buyer requests inspection → garage accepts → starts → submits report → buyer sees notification via SSE, downloads PDF, leaves review → admin analytics reflect it. It must exit non-zero on any failure.

Report test counts and coverage per module at the end. Do not delete or weaken tests to make them pass.

---

## 10. DOCUMENTATION DELIVERABLES

Create/update (all consistent with the real code — regenerate contracts from the running services, don't hand-write fiction):

- `README.md` (what it is, architecture diagram, quick start in ≤ 5 commands, demo credentials, ports, troubleshooting, test commands, known limitations).
- `docs/architecture.md` rewritten: C4-style diagrams (Mermaid), service responsibility table, protocol-choice justification per service, data ownership, the three orchestrated workflows as sequence diagrams, security model, failure/compensation behaviour.
- `docs/COURSE_MAPPING.md` (see §0), `docs/DECISIONS.md`, `docs/erd.md` (Mermaid ER diagram per database), `docs/security.md`, `docs/testing.md`.
- Contracts: `docs/api/openapi.yaml`, `docs/api/garageVerification.wsdl` (+ XSD), `docs/api/schema.graphqls`, `proto/inspection_events.proto`; plus `docs/api/examples/` with ready-to-run `curl` for REST, a SOAP envelope per operation, GraphQL queries, and `grpcurl` commands.
- `docs/DEMO_SCRIPT.md`: a 10-minute presentation walkthrough hitting every protocol, the saga (including a deliberately failed step showing compensation), and the live SSE notification.
- A Postman/Bruno or `.http` collection.

---

## 11. EXECUTION PLAN (follow in order; verify after each stage)

**Stage 1 — Audit & green build.** Read all docs. Build every module (`mvn -B verify` each). Fix compile/dependency problems minimally. Write `docs/AUDIT.md` listing: what works (proven by running), what is broken, what is missing. Run the existing compose stack and record what actually starts.
**Stage 2 — Foundation.** Root pom/scripts, `.env.example`, `.gitignore`, shared `/proto`, Postgres + Flyway for REST and SOAP, remove `ddl-auto=update`. Existing tests green.
**Stage 3 — Security core.** JWT issuance (REST), validation (gateway + services), refresh tokens, RBAC, internal auth, rate limiting, uniform errors. Frontend login moved to JWT.
**Stage 4 — REST completion.** CRUD gaps, availability/appointments, ticket state machine, concurrency guards, audit log, reports + amendments, reviews, analytics, seed data, OpenAPI export.
**Stage 5 — New services.** `document-service`, then `notification-service` (with gRPC resume), wiring into REST/SOAP.
**Stage 6 — Protocol extensions.** SOAP new operations, gRPC proto v1.1 + persistence + health, GraphQL dashboards + batching.
**Stage 7 — Orchestrator.** Extract, implement Workflows A/B/C with timeouts/retries/circuit breakers/compensation/idempotency; reconciliation job.
**Stage 8 — Gateway finish.** All routes, filters, docs page, tests.
**Stage 9 — Frontend.** Modularize, design system, every screen in §7, SSE, uploads, charts; remove every dead control.
**Stage 10 — Docker, k8s, tests, docs, demo.** Full `docker compose up --build` from a clean volume state, run the smoke test, run all unit/integration tests, finalize docs.

After each stage: compile, run that stage's tests, re-run all earlier tests, fix regressions, append a short entry to `docs/PROGRESS.md` (done / remaining / risks).

---

## 12. RULES

- Inspect before modifying; reuse working code (package `tn.enicar.soc.*`, existing naming). Do not rewrite for taste.
- Controllers thin, logic in services, DTOs not entities, centralized exception handling, validation on every input, meaningful names, no unnecessary dependencies.
- No placeholder UI, no hardcoded statistics, no fake data presented as real, no unfinished `TODO`s for essential behaviour. Demo data must be labelled DEMO.
- No silent architecture changes: every deviation from this document goes in `DECISIONS.md`.
- Never commit secrets. Never weaken security to make a test or demo pass.
- If a library version in Spring Boot 4.x / Spring gRPC is unavailable or buggy, pick the nearest working version and document it.
- Be honest in every report: separate **verified by running**, **implemented but untested**, and **not done**.

---

## 13. DEFINITION OF DONE (all must be true, with evidence)

- [ ] `mvn -B verify` from the repo root passes for all modules (paste the summary).
- [ ] `docker compose up --build` from a clean state starts **all** containers healthy: postgres, rest, soap, graphql, grpc, notification, document, orchestrator, api-gateway, frontend — and the only host-published ports are 3000 and 8080.
- [ ] `scripts/smoke-test` passes end to end through the gateway.
- [ ] Six functional services exist and each is genuinely used by the business workflow (REST, SOAP, GraphQL, gRPC, Notification/SSE, Document) — none exists only to be counted.
- [ ] Orchestrator workflows A, B, C work, and compensation is demonstrated by a test.
- [ ] Unapproved garages can never receive an executable assignment (tests for PENDING, UNDER_REVIEW, REJECTED, SUSPENDED, SOAP down).
- [ ] No double booking under concurrency; one active assignment per ticket; submitted reports immutable.
- [ ] Authorization matrix test passes; no IDOR; no role escalation; no public access to verification documents.
- [ ] All four roles can complete their journeys in the browser with no dead buttons.
- [ ] OpenAPI, WSDL, SDL, `.proto` are generated from / consistent with the running code and served via the gateway docs page.
- [ ] README quick start works verbatim on a fresh machine (Docker + a JDK only, if the build is containerized).
- [ ] `docs/PROGRESS.md` final entry lists remaining limitations honestly.

**Priority order if time runs short:** (1) green build + one-command Docker start, (2) gateway JWT + RBAC, (3) orchestrator saga with approval enforcement, (4) the two new services working end to end, (5) REST completion + tests, (6) frontend polish, (7) docs. Never sacrifice (1)–(3) for polish.

Start with Stage 1. Report your audit findings before changing architecture.
