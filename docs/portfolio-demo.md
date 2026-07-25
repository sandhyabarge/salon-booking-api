# Portfolio demo

This walkthrough lets a reviewer evaluate the project in about two minutes.

## What to demonstrate

1. Start the stack with `docker compose up --build`.
2. Open Swagger UI and register a provider.
3. Authorize as the provider, then create a service and future availability slot.
4. Register and authorize as a customer.
5. Book the slot and show the `201 Created` response.
6. Open Mailpit and show the captured booking confirmation.
7. Return to Swagger and demonstrate that a second booking of the same slot returns `409 Conflict`.
8. Schedule a reminder earlier than the appointment start.

## Screenshots

### Interactive API documentation

![Swagger UI](../swagger-UI-snapshot.png)

### Containerized services

![Docker deployment](../salon-app-docker-snapshot.png)

### Captured email notification

![Mailpit notification](../Email%20Notification%20Snapshot.png)

## Suggested Upwork description

**Secure Salon Booking REST API — Java, Spring Boot, PostgreSQL**

Designed and built a containerized booking backend for appointment-based businesses. Implemented JWT authentication, customer/provider permissions, transactional scheduling, double-booking prevention, atomic rescheduling, automated email reminders, OpenAPI documentation, Flyway migrations, and integration tests. The Docker Compose environment includes PostgreSQL and Mailpit for reproducible local demonstrations.
