# REST OpenAPI Endpoints Summary

Live OpenAPI 3.0 JSON: `/api/docs/openapi` | Swagger UI: `/docs/ui` (via gateway)

- **Auth & Profile (`/api/auth`, `/api/profile`):** `register`, `login`, `refresh`, `logout`, `.well-known/jwks.json`, `me`, `PUT /api/profile`, `POST /api/profile/password`
- **Vehicles (`/api/vehicles`):** `POST`, `GET`, `GET /{id}`, `PUT /{id}`, `DELETE /{id}`, `GET/POST/DELETE /{id}/images`, `GET /{id}/reports`
- **Public Marketplace (`/api/public/listings`):** `GET` (search/filter/paginate), `GET /{id}` (full detail + seller contact), `GET /{id}/images/{imageId}` (public JPEG/PNG/WebP bytes)
- **Marketplace (`/api/listings`, `/api/seller/listings`, `/api/inquiries`):** browse/search, publish/update/status/delete, `POST /{id}/images`, `PATCH /{id}/images/{imageId}/main`, `DELETE /{id}/images/{imageId}`, buyer inquiries & seller accept/decline
- **Garages (`/api/garages`, `/api/admin/garages`):** `nearby`, `/{id}/slots`, `/{id}/reviews`, `applications`, `mine` (PUT, documents, availability, exceptions), admin `pending` & `status` (approve/reject/suspend)
- **Bookings (`/api/bookings`, `/api/garage/bookings`, `/api/seller/bookings`):** create, list, `GET /{id}` (ETag), `cancel`, `reschedule`, seller `confirm`/`reject`, garage `assign`/`accept`/`reject`/`start`/`complete`
- **Reports & Reviews:** `GET /api/reports/categories`, `PUT /api/bookings/{id}/report`, `POST /submit`, `GET`, `POST /amendments`, `GET /pdf`, `POST /api/bookings/{id}/review`
- **Documents (`/api/documents`):** `POST` multipart, `GET`, `GET /{id}`, `POST /{id}/signed-url`, `GET /{id}/download`, `DELETE /{id}`
- **Notifications (`/api/notifications`):** `GET`, `POST /{id}/read`, `POST /read-all`, `POST /stream-ticket`, `GET /stream` (SSE)
- **Orchestrator (`/api/workflows`):** `POST /bookings`, `POST /garages/onboard`, `POST /reports/{ticketId}/complete`, `GET`, `GET /{id}`
- **Admin:** `/api/admin/analytics`, `/api/admin/users`, `/api/admin/audit-logs`

