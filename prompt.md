# MASTER ENGINEERING PROMPT — AUTOINSPECT
## Professional Vehicle Inspection & Diagnostic Marketplace

> **Scope amendment:** The user's latest direction removes payment/escrow,
> diagnostic reports, and buyer reviews/ratings from this project. Any
> conflicting requirements below are superseded. Garage approval and seller
> decisions on purchase inquiries remain part of the marketplace.

Act as a principal software architect, senior full-stack engineer, distributed systems engineer, database architect, UI/UX designer, and technical lead.

Your mission is to analyze, architect, develop, test, and deliver a complete, professional vehicle inspection and diagnostic marketplace called **AutoInspect**.

This is a university engineering project for the Service Oriented Computing (SOC) course. The application must be developed with professional software engineering practices while satisfying ALL the technical and academic requirements documented in the provided project files.

Do not treat this as a basic CRUD application or a collection of disconnected dashboards. Build a coherent, functional business platform.

---

# PHASE 0 — MANDATORY PROJECT ANALYSIS

Before writing or modifying ANY code:

1. Inspect the entire existing VS Code workspace.
2. Locate and read:
   - The main project description Markdown file.
   - TP 1 Markdown reference.
   - TP 2 Markdown reference.
   - TP 3 Markdown reference.
3. Identify all technical requirements, frameworks, technologies, implementation constraints, expected architecture, protocols, and deliverables.
4. Extract the requirements from these documents and map them to the AutoInspect business domain.
5. Identify existing code, configurations, dependencies, and reusable components.
6. Inspect the current database structure if one exists.
7. Do not replace existing working implementations without understanding them.
8. If the required documents cannot be found, explicitly report which documents are missing. Do not fabricate their requirements.

**Critical:** The course project description takes priority over personal technical preferences. Every mandatory academic requirement must be respected.

Before implementation, produce:

- A concise technical assessment.
- A proposed architecture.
- A service responsibility map.
- A database entity relationship design.
- A list of implementation phases.
- A mapping between course requirements and planned features.

Then proceed with implementation in manageable stages.

# PHASE 1 — BUSINESS CONCEPT

AutoInspect is an online marketplace connecting:

1. People interested in purchasing used vehicles.
2. Vehicle owners and sellers.
3. Verified automotive mechanics and diagnostic technicians.
4. Approved automotive garages.
5. Platform administrators.

The main objective is to allow a potential car buyer to request a professional vehicle inspection before purchasing a vehicle.

The platform connects the customer with an authorized technician, schedules an inspection, manages the inspection ticket, and delivers a structured diagnostic report.

The platform must establish trust through mandatory mechanic and garage verification.

# PHASE 2 — ACTORS AND PERMISSIONS

Implement a secure role-based access control system (RBAC).

## A. CAR BUYER

The buyer must be able to:

- Register and authenticate.
- Manage their personal profile.
- Browse available inspection services.
- Search for technicians and approved garages.
- Submit a vehicle inspection request.
- Provide vehicle details:
  - Make.
  - Model.
  - Manufacturing year.
  - Registration number.
  - VIN (where available).
  - Mileage.
  - Fuel type.
  - Transmission.
  - Vehicle location.
  - Additional information.
- Select an inspection package.
- Choose a preferred date and time.
- View available inspection appointments.
- Submit an inspection booking.
- Track ticket status.
- View the assigned mechanic and garage.
- Receive booking confirmations and notifications.
- Access completed inspection reports.
- View vehicle condition assessments.
- Download reports.
- Review and rate the technician after completion.
- View their inspection history.

The buyer must never access another buyer's private information or inspection reports.

## B. CAR SELLER

The seller must be able to:

- Register and authenticate.
- Create and manage their seller profile.
- Register vehicles for inspection.
- Provide complete vehicle information.
- Upload vehicle photographs and supporting documents.
- Receive inspection requests.
- Accept or reject requests when seller authorization is required.
- Coordinate vehicle availability and inspection location.
- View scheduled inspections.
- Access inspection results according to the platform's privacy rules.
- Manage their vehicle listings.
- View their inspection history.

The system must distinguish vehicle ownership from inspection authorization.

A seller must not be able to modify a completed technician report.

## C. MECHANIC / TECHNICIAN

Mechanics must undergo administrative verification before performing inspections.

Implement a mechanic application process containing:

- Full name and contact information.
- Professional experience.
- Specializations.
- Certifications and qualifications.
- Identification documents.
- Professional documents.
- Associated garage, if applicable.
- Profile photograph.
- Availability schedule.

Mechanic approval workflow:

PENDING → UNDER_REVIEW → APPROVED or REJECTED.

Only APPROVED mechanics can:

- Appear in the verified technician directory.
- Receive inspection assignments.
- Accept or reject tickets.
- Schedule inspections.
- Perform inspections.
- Submit diagnostic reports.

The mechanic dashboard must include:

- Profile and verification status.
- Assigned tickets.
- Available tickets.
- Appointment calendar.
- Upcoming inspections.
- Completed inspections.
- Earnings or compensation information if payment functionality is implemented.
- Ratings and reviews.
- Notifications.

### Inspection execution

Provide a structured inspection form covering:

1. Engine condition.
2. Transmission and clutch.
3. Braking system.
4. Suspension and steering.
5. Tires and wheels.
6. Electrical systems.
7. Battery.
8. Cooling system.
9. Bodywork and paint.
10. Interior condition.
11. Odometer and mileage consistency.
12. Diagnostic trouble codes (OBD-II), when available.
13. General roadworthiness.

Each inspection category should support:

- Condition: GOOD / WARNING / CRITICAL / NOT_INSPECTED.
- Description.
- Technician observations.
- Optional photographs.
- Recommendations.

The technician must be able to submit a final report containing:

- Overall vehicle condition.
- Detailed inspection results.
- Identified defects.
- Safety concerns.
- Estimated repair costs, where possible.
- Recommendations.
- Inspection date.
- Technician identity.
- Garage information.
- Final assessment.

A submitted report must become immutable for ordinary users. Any correction must follow an auditable amendment process.

## D. ADMINISTRATOR

The administrator has the highest level of platform control.

Build a complete administration dashboard.

### Mechanic management

- View all mechanic applications.
- Inspect submitted documents.
- Approve or reject applications.
- Request additional documents.
- Suspend or reactivate mechanics.
- View verification history.
- Monitor performance and ratings.

### Garage management

Garages must also undergo independent verification.

Garage application information:

- Official garage name.
- Business registration information.
- Address.
- Contact details.
- Location.
- Available services.
- Equipment information.
- Working hours.
- Photographs.
- Supporting legal documents.
- Associated mechanics.

Garage approval workflow:

PENDING → UNDER_REVIEW → APPROVED or REJECTED.

Only approved garages can receive platform inspection assignments.

An administrator must be able to:

- Verify garage information.
- Approve or reject garage applications.
- Suspend garages.
- Manage associated mechanics.
- Monitor garage availability.
- View garage inspection history.

### Platform management

The administrator must also manage:

- Buyers.
- Sellers.
- Mechanics.
- Garages.
- Inspection tickets.
- Inspection reports.
- Appointments.
- Service packages.
- Categories.
- Reviews.
- Complaints.
- Notifications.
- Platform settings.

### Administrative analytics

Provide meaningful dashboard statistics:

- Total registered users.
- Number of buyers and sellers.
- Total mechanics.
- Pending mechanic applications.
- Approved mechanics.
- Pending garage applications.
- Approved garages.
- Total inspection requests.
- Pending tickets.
- Accepted tickets.
- Completed inspections.
- Cancelled inspections.
- Average technician ratings.
- Monthly booking statistics.
- Inspection distribution by location.

Use real database information rather than hardcoded statistics.

# PHASE 3 — CORE BUSINESS WORKFLOW

Implement the following end-to-end workflow.

## Vehicle inspection booking

1. A buyer creates an account.
2. The buyer submits a vehicle inspection request.
3. The buyer provides vehicle details and the vehicle location.
4. The buyer selects an inspection package.
5. The buyer selects an appointment preference.
6. The system validates the request.
7. The platform identifies eligible, approved mechanics and garages.
8. An eligible mechanic receives the inspection ticket.
9. The mechanic accepts or rejects the assignment.
10. The buyer and seller receive relevant notifications.
11. The inspection is scheduled.
12. The mechanic performs the inspection.
13. The mechanic completes the inspection checklist.
14. The mechanic submits the final report.
15. The buyer receives access to the completed report.
16. The buyer can rate the service.

Implement clear ticket statuses, for example:

CREATED
PENDING_SELLER_CONFIRMATION
PENDING_ASSIGNMENT
ASSIGNED
ACCEPTED
SCHEDULED
IN_PROGRESS
COMPLETED
CANCELLED
REJECTED

Use validated state transitions. Prevent invalid transitions and duplicate assignments.

The seller confirmation step must be configurable according to the booking scenario.

# PHASE 4 — SERVICE-ORIENTED ARCHITECTURE

This is a Service Oriented Computing academic project.

Study the course documents and implement all mandatory communication protocols.

If the course specification requires SOAP, REST, GraphQL and gRPC, implement all four meaningfully.

Do not create artificial endpoints just to claim protocol compliance.

Propose service boundaries based on actual business responsibilities.

Suggested responsibilities:

## REST SERVICE — User, Vehicle and Booking Management

Responsible for:

- Authentication-related resources where appropriate.
- User profiles.
- Vehicle management.
- Inspection requests.
- Booking CRUD.
- Technician availability.
- Garage availability.
- Service packages.

Expose properly structured REST endpoints.

Provide OpenAPI documentation.

## SOAP SERVICE — Verification and Administrative Records

Use SOAP for a meaningful structured enterprise-style service.

Suggested responsibilities:

- Mechanic credential verification.
- Garage verification records.
- Approval status retrieval.
- Formal verification history.
- Certified inspection record retrieval.

Implement WSDL documentation and meaningful SOAP operations.

## GRAPHQL SERVICE — Consolidated Dashboards

Provide flexible queries for:

- Buyer dashboards.
- Mechanic dashboards.
- Garage dashboards.
- Administrative analytics.
- Vehicle inspection histories.
- Consolidated ticket information.
- Inspection report details.

Use GraphQL queries and mutations where appropriate.

Provide an SDL schema.

Avoid excessive database queries and N+1 problems.

## gRPC SERVICE — Real-Time Notifications and Assignment Events

Use gRPC for communication requiring efficient service-to-service communication.

Possible functionality:

- Real-time ticket assignment events.
- Technician availability updates.
- Inspection status notifications.
- Real-time administrative event notifications.
- Streaming booking updates.

Use a properly defined .proto file.

Do not use gRPC unnecessarily for ordinary frontend CRUD operations.

## ORCHESTRATION SERVICE

Implement an integration/orchestration component that coordinates business processes across services.

Example:

When a buyer creates an inspection request:

1. REST receives the booking request.
2. The orchestration layer checks the mechanic's approval through SOAP.
3. It checks garage approval through SOAP.
4. It validates availability through REST.
5. It creates or updates the assignment.
6. GraphQL exposes the consolidated booking information.
7. gRPC broadcasts the assignment event.

Implement error handling, timeouts, and failure recovery.

Never allow an unapproved mechanic or garage to receive an executable assignment.

If the academic specification requires a different service allocation, follow it and document the architectural decision.

# PHASE 5 — API GATEWAY

Implement a centralized API Gateway.

Requirements:

- Single entry point for the web frontend.
- Route requests to the appropriate services.
- Centralized authentication validation.
- Authorization enforcement.
- CORS configuration.
- Request validation where appropriate.
- Consistent error responses.
- Logging.
- Health checks.

The gateway must not become a monolithic business-logic component.

Keep business rules inside their responsible services.

# PHASE 6 — DATABASE DESIGN

Design a normalized relational database.

Consider these entities:

- User
- Role
- BuyerProfile
- SellerProfile
- MechanicProfile
- MechanicApplication
- Garage
- GarageApplication
- GarageMechanic
- Vehicle
- VehicleImage
- InspectionPackage
- InspectionTicket
- Appointment
- TicketAssignment
- TechnicianAvailability
- InspectionReport
- InspectionCategory
- InspectionFinding
- InspectionImage
- Review
- Notification
- VerificationRecord
- AuditLog

Define:

- Primary keys.
- Foreign keys.
- Relationships.
- Unique constraints.
- Indexes.
- Appropriate enums.
- Created and updated timestamps.
- Referential integrity.

Use transactions for operations that must remain consistent.

Avoid storing the same business information redundantly across services.

If using separate service databases is required by the academic microservices architecture, establish clear ownership and integration contracts.

# PHASE 7 — SECURITY

Security is mandatory.

Implement:

- Secure authentication.
- Password hashing using BCrypt or an equivalent secure algorithm.
- Role-based authorization.
- Backend permission checks.
- Protected administrative routes.
- Secure file upload validation.
- Input validation.
- SQL injection protection.
- CORS restrictions.
- Rate limiting where appropriate.
- Secure error handling.
- Audit logs for administrative actions.
- Protection against unauthorized inspection report modifications.

Never trust frontend role checks alone.

Never expose sensitive verification documents publicly.

A buyer must not be able to impersonate a mechanic or administrator by modifying request parameters.

# PHASE 8 — FRONTEND AND UI/UX

Build a modern, professional, responsive interface.

The visual direction should resemble a premium automotive technology platform, not a generic university CRUD project.

Design language:

- Clean and modern.
- Professional automotive identity.
- Consistent spacing and typography.
- Excellent visual hierarchy.
- High-quality cards.
- Clear status indicators.
- Responsive layouts.
- Thoughtful loading, empty and error states.
- Accessible forms.
- Consistent navigation.
- Professional charts and tables.

Use a coherent design system with reusable components.

## Public website

Create:

- Landing page.
- How it works.
- Inspection packages.
- Find a mechanic.
- Find a garage.
- About us.
- Contact.
- Login.
- Registration.

The landing page should clearly explain the value proposition: professional vehicle inspection before buying a used car.

## Role-specific interfaces

Create separate dashboard experiences for:

- Buyer.
- Seller.
- Mechanic.
- Administrator.

Each dashboard must show only relevant features.

The administrator dashboard should have a complete sidebar navigation, statistics, data tables, filters, approval queues, and detailed management pages.

The mechanic dashboard should emphasize assignments, calendar and inspection execution.

The buyer dashboard should emphasize booking progress, vehicle information and reports.

The seller dashboard should emphasize vehicles, requests and scheduling.

Avoid placeholder buttons and fake functionality.

Every visible action must have a meaningful implementation.

# PHASE 9 — DOCKER AND DEPLOYMENT

Containerize every required microservice.

Provide:

- Dockerfile for each service.
- Docker Compose configuration.
- Environment-based configuration.
- Database configuration.
- Service health checks.
- Correct service networking.
- Persistent database volumes.
- Environment variable examples.

The entire system should be launchable through a documented command.

Do not hardcode production credentials.

# PHASE 10 — TESTING AND DOCUMENTATION

Implement:

- Unit tests.
- Integration tests.
- REST API tests.
- SOAP operation tests.
- GraphQL query and mutation tests.
- gRPC communication tests.
- Authentication tests.
- Authorization tests.
- Mechanic approval tests.
- Garage approval tests.
- Booking workflow tests.
- Inspection report tests.

Pay particular attention to these business rules:

1. Pending mechanics cannot accept inspection assignments.
2. Pending garages cannot host platform inspections.
3. A mechanic cannot accept overlapping appointments.
4. A ticket cannot have multiple active assignments.
5. Completed reports cannot be modified directly.
6. Users cannot access unauthorized resources.
7. A cancelled booking cannot be started.
8. A buyer cannot rate an inspection that has not been completed.

Generate and maintain technical documentation:

- System architecture.
- Service responsibilities.
- Database ER diagram.
- REST OpenAPI.
- SOAP WSDL.
- GraphQL SDL.
- gRPC proto definitions.
- API usage examples.
- Docker instructions.
- Installation instructions.
- Test execution instructions.

# PHASE 11 — DEVELOPMENT RULES

Follow these rules throughout development:

1. Inspect before modifying.
2. Reuse existing code where appropriate.
3. Respect the TP reference implementations.
4. Follow the project description exactly for mandatory requirements.
5. Use clean architecture and separation of concerns.
6. Keep controllers thin.
7. Put business logic in services.
8. Use DTOs rather than exposing database entities directly.
9. Centralize exception handling.
10. Validate all incoming requests.
11. Use meaningful naming conventions.
12. Avoid unnecessary dependencies.
13. Never introduce fake data as a replacement for real functionality.
14. Seed only clearly identified demonstration data.
15. Do not leave TODOs for essential functionality.
16. Do not claim that a feature works unless it has been implemented and tested.
17. Do not silently change the architecture.
18. Document significant technical decisions.

# PHASE 12 — EXECUTION STRATEGY

Do not attempt to generate the entire system in one uncontrolled code-generation operation.

Work incrementally:

PHASE A: Analyze the workspace and academic references.

PHASE B: Produce the system architecture and database design.

PHASE C: Establish the project structure and development environment.

PHASE D: Implement authentication and user management.

PHASE E: Implement mechanic and garage registration and approval.

PHASE F: Implement vehicle management and inspection booking.

PHASE G: Implement technician assignments and inspection execution.

PHASE H: Implement diagnostic reports and reviews.

PHASE I: Implement SOAP, REST, GraphQL and gRPC integrations according to the course specification.

PHASE J: Implement orchestration and API Gateway.

PHASE K: Implement and polish all frontend dashboards.

PHASE L: Add Docker, tests and documentation.

After every phase:

- Compile the project.
- Run relevant tests.
- Fix regressions.
- Verify that existing features still work.
- Report completed features and remaining work.

If a critical decision cannot be made from the provided documents, explain the uncertainty and ask for clarification instead of inventing a requirement.

# FINAL ACCEPTANCE CRITERIA

The project is considered complete only when:

- All four actors can use their respective interfaces.
- Authentication and authorization work.
- Mechanics require administrative approval.
- Garages require independent administrative approval.
- Buyers can request vehicle inspections.
- Sellers can manage vehicle access and confirmations.
- Approved mechanics can receive and execute inspection tickets.
- Appointment scheduling prevents conflicts.
- Inspection reports can be completed and accessed by authorized users.
- The administrator can manage and monitor the platform.
- All mandatory SOC protocols are genuinely implemented.
- The API Gateway works.
- The orchestration workflow works.
- Docker deployment works.
- Technical documentation is available.
- Critical business workflows pass automated tests.

**Your priority is to deliver a coherent, secure, genuinely functional engineering application—not merely an attractive frontend or a large quantity of generated code.**

Start with PHASE 0. Inspect the actual workspace and all four academic reference documents before deciding on implementation details.