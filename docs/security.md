# Security Architecture

- **Authentication:** RS256 asymmetric JWT (15-min TTL) issued by `rest-service`; public key distributed via `/api/auth/.well-known/jwks.json`. Browser stores access token strictly in JS memory.
- **Refresh Tokens:** 7-day rotating opaque tokens stored as SHA-256 hashes in `refresh_tokens`, delivered in `HttpOnly; SameSite=Strict` cookie scoped to `/api/auth`, with reuse-detection family revocation.
- **RBAC:** Roles `BUYER`, `SELLER`, `GARAGE`, `ADMIN` enforced at `api-gateway` and method-level `@PreAuthorize` + ownership checks in services.
- **Service-to-Service:** `/api/internal/**` denied at `api-gateway` and protected by `X-Internal-Token` constant-time validation in `rest-service`, `notification-service`, and `grpc-service`. SOAP `/ws` requires `gv:ApiKey` header.
- **Uploads & SSE:** `document-service` validates magic bytes (JPEG, PNG, WEBP, PDF), computes SHA-256, checks ownership via internal API, and signs downloads with HMAC-SHA256 + expiry. `notification-service` uses single-use 60s stream tickets for `EventSource`.
- **Rate Limiting & Headers:** Brute-force login protection in `rest-service`, IP rate limit on `/api/auth/**` at `api-gateway`, `X-Content-Type-Options`, `X-Frame-Options: DENY`, strict CORS.

