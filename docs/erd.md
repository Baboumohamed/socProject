# Entity Relationship Overview

```mermaid
erDiagram
  USER_ACCOUNTS ||--o{ VEHICLES : owns
  USER_ACCOUNTS ||--o| GARAGES : operates
  USER_ACCOUNTS ||--o{ INSPECTION_TICKETS : books
  VEHICLES ||--o| CAR_LISTINGS : listed_as
  VEHICLES ||--o{ VEHICLE_IMAGES : has
  GARAGES ||--o{ GARAGE_AVAILABILITY_SCHEDULES : defines
  GARAGES ||--o{ GARAGE_SLOT_LOCKS : locks
  GARAGES ||--o{ INSPECTION_TICKETS : performs
  INSPECTION_PACKAGES ||--o{ INSPECTION_TICKETS : uses
  INSPECTION_TICKETS ||--o| INSPECTION_REPORTS : produces
  INSPECTION_REPORTS ||--o{ INSPECTION_FINDINGS : contains
  INSPECTION_REPORTS ||--o{ REPORT_AMENDMENTS : amended_by
  INSPECTION_TICKETS ||--o| REVIEWS : rated_by
```

- Separate PostgreSQL 15 schemas/databases per service: `rest_db`, `soap_db`, `notification_db`, `document_db`, `orchestrator_db`, `grpc_db`, all managed by Flyway (`ddl-auto=validate`).

