# AutoInspect Live Demo Script

1. Start stack: `./scripts/up.sh` and open `http://localhost:3000`.
2. Sign in as Seller (`seller@autoinspect.tn` / `AutoInspect2026!`), inspect seeded listings, optionally upload a photo (`document-service` magic-byte check) and publish a listing.
3. Open another tab / sign in as Buyer (`buyer@autoinspect.tn`), browse listings, search verified garages near Tunis, pick a live available slot, and book using the orchestrated workflow (`Idempotency-Key`).
4. Sign in as Garage (`garage@autoinspect.tn`), accept/schedule, start the inspection, fill the 13-category checklist, and submit the immutable report.
5. Switch back to Buyer: observe real-time SSE notification bell, view the report, download the OpenPDF report, and submit a 5-star review.
6. Sign in as Admin (`admin@autoinspect.tn`) to show live SVG analytics charts, garage approval/suspension controls, and audit logs.
7. Show `/docs/ui`, `/graphiql`, `/ws/garageVerification.wsdl`, and `/actuator/health`.

