# Testing & Verification Guide

- **Unit & Integration Suite (`mvn -q -B verify`):**
  - `api-gateway`: JWT auth/RBAC, internal route blocking, routing + SSE `X-Accel-Buffering: no`, `503` fallback, aggregated `/actuator/health`.
  - `rest-service`: JWT rotation/reuse/rate-limit, booking state machine & slot locks, ETag/`If-Match`, 13-category report immutability, amendment, OpenPDF generation, review uniqueness, analytics.
  - `soap-service`: WSDL publication, `ApiKey` enforcement, credentials verification, history, certified inspections, SOAP faults.
  - `graphql-service`: Public queries, auth forwarding, `@BatchMapping` N+1 batching, depth/complexity limits.
  - `grpc-service`: Unary, server streaming, client streaming, bidirectional streaming, dedup, replay bounds.
  - `document-service`: Magic-byte validation, SHA-256, internal RBAC denial, HMAC signed URL verification.
  - `notification-service`: Internal dispatch, dedup, read ownership, single-use SSE stream ticket.
  - `orchestrator-service`: RBAC and `Idempotency-Key` replay.
- **Frontend Syntax Check:** `node --check frontend/js/*.js`
- **End-to-End Docker Smoke Test:** `./scripts/smoke-test.sh` (or `scripts/smoke-test.ps1`).

