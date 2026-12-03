# AutoInspect Architecture

```mermaid
flowchart LR
  UI["Frontend (Nginx :3000)"] --> GW["api-gateway (:8080)"]
  GW --> REST["rest-service (:8081)"]
  GW --> SOAP["soap-service (:8082)"]
  GW --> GQL["graphql-service (:8083)"]
  GW --> NOTIF["notification-service (:8084)"]
  GW --> DOC["document-service (:8085)"]
  GW --> ORCH["orchestrator-service (:8086)"]
  REST --> SOAP
  REST --> GRPC["grpc-service (:9090 / :9091)"]
  NOTIF --> GRPC
  NOTIF --> REST
  DOC --> REST
  GQL --> REST
  ORCH --> REST
  ORCH --> SOAP
  ORCH --> NOTIF
```

- **Auth:** `rest-service` signs 15-min RS256 JWTs and publishes JWKS at `/api/auth/.well-known/jwks.json`; gateway and downstream services verify independently. Refresh tokens rotate via SHA-256 hashes in `rest_db` (`HttpOnly; SameSite=Strict` cookie).
- **Internal calls:** Service-to-service endpoints under `/api/internal/**` and gRPC calls require `X-Internal-Token` (`x-internal-token` metadata), blocked externally at `api-gateway`.
