# AutoInspect Architecture

## Assessment

The workspace has five independent Spring Boot 4.2 / Java 21 services: an API
gateway and REST, SOAP, GraphQL, and gRPC. The baseline had only generated
entry points; the REST marketplace supports role-based accounts, public car
browsing, seller listings, buyer inquiries, garage approval and inspection
requests. SOAP garage verification, GraphQL marketplace operations, and a gRPC
inspection-event stream are implemented, with the current limitations listed
below.

The course project brief names Smart Healthcare, while the supplied master
prompt names AutoInspect. The user selected AutoInspect. The course documents
will therefore guide protocol implementation, while the AutoInspect prompt
defines the business domain. The REST, SOAP, and GraphQL TPs are present; no
separate gRPC TP was found, so gRPC follows the main course brief and master
prompt.

## Scope decision

Per the user's latest direction, payments/escrow, diagnostic reports, and
buyer reviews/ratings are out of scope. Garage approval and seller inquiry
decisions remain supported workflows; they are not customer reviews.

## Architecture

The browser uses the API Gateway as its only entry point. The Gateway routes
requests and applies shared transport concerns; domain rules remain in their
owning services. REST owns marketplace and booking data, mirrors garage
application/status changes through SOAP, and exposes a gRPC event broker for
service-to-service inspection events. GraphQL provides a marketplace API and
delegates domain reads and writes to REST.

Each service owns its data. Cross-service references use stable identifiers
and service contracts, not cross-database foreign keys. A relational database
backs transactional REST data; verification records are owned by SOAP.
GraphQL currently delegates to REST rather than maintaining a projection.
Sensitive verification documents are never exposed through public directory
queries.

## Service responsibilities

| Component | Protocol / responsibility |
|---|---|
| API Gateway | Single browser entry point; routes REST, GraphQL, and SOAP HTTP traffic; shared CORS, error shape, health endpoints |
| REST service | Buyer/seller/garage accounts, vehicle ownership, public listings, purchase inquiries, approved garage directory, inspection packages and requests |
| SOAP service | Garage verification registration, status changes, and audit history; generated WSDL |
| GraphQL service | Public car/package/garage queries and authenticated buyer/seller operations delegated to REST |
| gRPC service | Validated, filtered inspection event publishing and server-streaming subscriptions |
| REST orchestration layer | Mirrors garage application and status changes to SOAP; publishes inspection request lifecycle events to gRPC |

## Data model

REST transactional ownership:

- `UserAccount` — identity and one of the BUYER, SELLER, GARAGE, or ADMIN roles. Public registration cannot create administrators.
- `Vehicle` — belongs to its authenticated owner and stores vehicle details and optional coordinates. Private registration/VIN fields are excluded from public listing responses.
- `CarListing` and `PurchaseInquiry` — seller-owned listings and buyer contact requests; accepting an inquiry reserves the listing.
- `Garage` — garage-owned application, approval status, contact details, and location. Only approved garages appear in public searches.
- `InspectionPackage` — available inspection service and price.
- `InspectionTicket` — buyer, exactly one owned vehicle or marketplace listing, package, selected approved garage, requested time, and status.
- Garage accounts confirm or reject assigned inspection requests; overlapping active appointments at the same garage are rejected using package duration.
- `Notification`, `AuditLog` — delivery state and security-sensitive actions.

SOAP verification ownership:

- `garage_verification` — current garage verification details and status.
- `garage_verification_audit` — append-only status and notes history.

Vehicle images and application documents should be stored as private file
objects with metadata and authorization checks, not as public URLs.

## Workflow invariants

1. A ticket progresses only through explicit, validated state transitions.
2. Garage approval requires the SOAP verification service and fails closed if its shared key is missing or the service is unavailable.
3. A garage has no overlapping active appointments; the booking transaction
   locks that garage while checking and reserving its time slot.

## Delivery phases

1. **Analysis and architecture:** inspect academic references and existing
   workspace; record the domain decision and service boundaries. (Complete.)
2. **Project foundation:** configure service ports, local persistence,
   gateway routes, health checks, Docker Compose, Kubernetes manifests, and an
   initial responsive public frontend. (Complete.)
3. **REST core:** buyer/seller/garage registration, protected vehicle ownership,
   public listings and nearby approved garages, inquiries, inspection
   requests, and focused tests. (Implemented.)
4. **Verification:** implemented SOAP WSDL garage verification and audit operations, wired into REST garage application and status changes. Mechanic-level verification and assignment are not modeled.
5. **Scheduling:** garage accounts view, confirm, or reject inspection
   requests; conflicting appointments are rejected.
6. **Protocol integration:** implemented GraphQL marketplace operations,
   gRPC event streaming, REST publishing of inspection lifecycle events, and
   REST OpenAPI documentation.
7. **Security and client:** backend role authorization and buyer, seller, and
   garage browser flows are implemented with loading/error/empty states. Safe
   file uploads remain future work.
8. **Deployment and acceptance:** containerize services, run workflow and
   protocol tests, and document startup and verification commands.

## Course requirement mapping

| Source requirement | AutoInspect application |
|---|---|
| REST TP: resource CRUD, Spring MVC/JAX-RS, HTTP testing, JSON/XML | Spring MVC resources for profiles, vehicles, packages, and bookings; OpenAPI and endpoint tests |
| SOAP TP: operations, WSDL, JAXB, SOAP client interoperability | Garage verification registration/status/history; generated WSDL and SOAP tests |
| GraphQL TP: schema, nested lookup, mutation, GraphiQL | Marketplace listing/package/garage queries and authenticated buyer/seller operations; SDL, tests, GraphiQL |
| Course brief: gRPC, gateway, orchestration, Docker, web client | gRPC inspection event publish/subscribe; gateway routes and containers configured |
| AutoInspect master prompt: approval, booking, RBAC, audit | Workflow invariants and domain model above; implement incrementally and verify each phase |

## Running the foundation

Set a shared internal SOAP key before starting the Compose stack:

```powershell
$env:AUTOINSPECT_SOAP_API_KEY = '<strong-random-value>'
$env:AUTOINSPECT_ADMIN_EMAIL = 'admin@example.com'
$env:AUTOINSPECT_ADMIN_PASSWORD = '<strong-random-value>'
docker compose up --build
```

Open `http://localhost:3000`; the gateway is also available on port
8080. Anyone can browse `/api/listings`, search `/api/garages/nearby`, and view
`/api/packages` without an account. Buyer and seller accounts can be registered
through `/api/auth/register`; garage accounts can submit an application, which
must be approved by an administrator. Sellers manage their own vehicles and
listings; buyers can contact sellers and request an inspection for their own
vehicle or an available marketplace listing. Requests require a selected
approved garage within 200 km. Public listing DTOs omit registration numbers
and VINs.

The SOAP WSDL is served at `/ws/garageVerification.wsdl` through the gateway
or directly by the SOAP service. REST mirrors garage applications and
administrator decisions to SOAP. Verification reads and writes require the
same non-empty `AUTOINSPECT_SOAP_API_KEY` for the REST and SOAP services. For
Kubernetes, create the secret before deploying:

```powershell
kubectl create secret generic autoinspect-soap-secret --from-literal=api-key='<strong-random-value>'
kubectl create secret generic autoinspect-admin-secret --from-literal=email='admin@example.com' --from-literal=password='<strong-random-value>'
```

REST OpenAPI docs and Swagger UI are available at `/api/docs/openapi` and
`/api/docs/ui`. GraphQL is available at `/graphql` and GraphiQL at `/graphiql`;
public marketplace queries and authenticated buyer/seller operations delegate
to REST. gRPC listens on port 9090 and supports filtered event publishing and
server-streaming subscriptions. REST publishes booking create, cancel, and
garage decision events; if gRPC is unavailable, the request returns 503 and
the REST transaction is rolled back.

Buyer, seller, and garage routes are role-protected. Admin registration is
disabled; bootstrap the administrator with `AUTOINSPECT_ADMIN_EMAIL` and
`AUTOINSPECT_ADMIN_PASSWORD`. Passwords are BCrypt hashed; state-changing API
calls require a CSRF cookie and HTTP Basic authentication. The browser keeps
the Basic credential in memory only. Use HTTPS and replace HTTP Basic before
production deployment. Starter package prices are illustrative; confirm
currency and pricing before launch. Seller identity verification is not
implemented. gRPC retains at most 1,000 events in
memory; event and deduplication state do not survive restart.
REST and SOAP updates use a synchronous cross-service call without a
distributed transaction; reconcile the verification record if a local commit
fails after SOAP accepts an update.

Build the same images with `docker compose build`, then deploy
`k8s/autoinspect.yaml` to a Kubernetes cluster that can access those images.
Expose the frontend with `kubectl port-forward service/frontend 3000:80`. The
REST service uses an H2 file database backed by a Docker named volume or a
Kubernetes PVC for local development; production deployment should replace it
with a managed relational database.
