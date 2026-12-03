# Course Brief Mapping — AutoInspect

| Course Brief Requirement | AutoInspect Equivalent | Implementation |
|---|---|---|
| REST API + OpenAPI/Swagger + CRUD + Validation | Marketplace, vehicles, garages, bookings, 13-category reports, reviews, analytics | `rest-service` (`/api/**`, `/api/docs/ui`) |
| SOAP / XML Web Service + WSDL + XSD + Faults | Garage verification authority & certified inspection registry | `soap-service` (`/ws/garageVerification.wsdl`) |
| GraphQL API + Queries/Mutations + DataLoader | Role dashboards, `vehicleHistory`, `@BatchMapping`, depth/complexity limits | `graphql-service` (`/graphql`) |
| gRPC Streaming + Protobuf | Inspection lifecycle event bus (unary, server/client/bidi streams) | `grpc-service` (`proto/inspection_events.proto`) |
| Service Orchestration + Resilience + Compensation | Booking, garage onboarding + reconciliation, report certification workflows | `orchestrator-service` (Resilience4j) |
| API Gateway + Routing + Security + Rate Limit | Single entry point, RS256 JWT validation, CORS, SSE unbuffered proxy, 503 handler | `api-gateway` (`:8080`) |
| Event-driven Notifications + Real-time Push | gRPC event consumer -> DB notifications -> single-use ticket SSE | `notification-service` (`:8084`) |
| Document / File Microservice | Magic-byte verified uploads, SHA-256, HMAC signed download URLs | `document-service` (`:8085`) |
| Containerization & Orchestration | Multi-stage Dockerfiles + Compose (10 services) + Kubernetes manifest | `docker-compose.yml`, `k8s/autoinspect.yaml` |

