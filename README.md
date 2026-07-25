# Salon Booking API

[![CI](https://github.com/sandhyabarge/salon-booking-api/actions/workflows/ci.yml/badge.svg)](https://github.com/sandhyabarge/salon-booking-api/actions/workflows/ci.yml)

A production-minded REST API for appointment-based businesses, built with Java 21 and Spring Boot 3.

The project demonstrates secure authentication, role-based authorization, transactional booking, concurrency protection, scheduled email delivery, API documentation, database migrations, automated tests, and containerized deployment.

## Highlights

- JWT registration and login with BCrypt password hashing
- `CUSTOMER` and `PROVIDER` authorization
- Provider-owned services and availability
- Search, pagination, sorting, and validation
- Customer booking, cancellation, and atomic rescheduling
- Double-booking prevention with pessimistic locks and overlap checks
- Durable confirmation, cancellation, rescheduling, and reminder emails
- Local SMTP testing with Mailpit
- RFC 9457 Problem Details error responses
- OpenAPI documentation and Swagger UI
- PostgreSQL production profile and H2 development/test profiles
- Versioned PostgreSQL schema managed by Flyway
- Integration tests and GitHub Actions CI

## Architecture

```text
HTTP / Swagger
      |
Controllers and validated DTOs
      |
Transactional application services
      |
Spring Data JPA repositories
      |
PostgreSQL / H2

Booking events -> durable notification records -> scheduled SMTP dispatcher
```

Packages are organized by feature: `auth`, `service`, `slot`, `appointment`, and `notification`. Cross-cutting security, error handling, and current-user resolution live in `config` and `common`.

## Technology

- Java 21
- Spring Boot 3.4
- Spring Security and JWT
- Spring Data JPA
- PostgreSQL and H2
- Flyway
- Spring Mail and Mailpit
- springdoc-openapi
- Maven, Docker Compose, and GitHub Actions

## Run with Docker

Prerequisites: Docker Desktop and Docker Compose.

```powershell
$env:JWT_SECRET = "replace-with-a-random-secret-of-at-least-32-bytes"
docker compose up --build
```

Services:

| Service | URL |
|---|---|
| Swagger UI | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| Health endpoint | http://localhost:8080/actuator/health |
| Mailpit inbox | http://localhost:8025 |
| Mailpit SMTP | localhost:1025 |

Docker Compose starts PostgreSQL, Mailpit, and the API. The API uses the `prod` profile, applies Flyway migrations, validates the mapped schema, and sends test email to Mailpit.

## Run locally

Prerequisites: JDK 21 and Maven 3.9+.

Start Mailpit:

```powershell
docker compose up -d mailpit
```

Start the API with the default development profile:

```powershell
mvn spring-boot:run
```

The development profile uses an in-memory H2 database. SMTP is available at `localhost:1025`, and captured messages appear at http://localhost:8025.

To run without SMTP:

```powershell
$env:EMAIL_ENABLED = "false"
mvn spring-boot:run
```

## Example workflow

Register a provider:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H "Content-Type: application/json" \
  -d '{"email":"provider@example.com","password":"password123","displayName":"Morgan","role":"PROVIDER"}'
```

Copy the returned token and create a service:

```bash
curl -X POST http://localhost:8080/api/services \
  -H "Authorization: Bearer REPLACE_WITH_PROVIDER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"name":"Haircut","description":"Wash and cut","price":35.00,"durationMinutes":45}'
```

Create a future slot:

```bash
curl -X POST http://localhost:8080/api/slots \
  -H "Authorization: Bearer REPLACE_WITH_PROVIDER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"serviceId":1,"startAt":"2027-01-20T10:00:00Z"}'
```

Register a customer, authorize with the customer token, and book:

```bash
curl -X POST http://localhost:8080/api/appointments \
  -H "Authorization: Bearer REPLACE_WITH_CUSTOMER_TOKEN" \
  -H "Content-Type: application/json" \
  -d '{"slotId":1,"notes":"First visit"}'
```

A booking confirmation is queued for both participants and delivered by the background dispatcher. See [docs/api-examples.md](docs/api-examples.md) for reminders, cancellation, and rescheduling examples.

## Important API routes

| Method | Path | Access | Purpose |
|---|---|---|---|
| `POST` | `/api/auth/register` | Public | Register a customer or provider |
| `POST` | `/api/auth/login` | Public | Obtain a JWT |
| `GET` | `/api/services` | Public | Search and page services |
| `POST/PUT/DELETE` | `/api/services[/{id}]` | Provider | Manage owned services |
| `GET` | `/api/slots` | Public | Find future availability |
| `POST/DELETE` | `/api/slots[/{id}]` | Provider | Manage owned availability |
| `POST` | `/api/appointments` | Customer | Book an available slot |
| `GET` | `/api/appointments` | Authenticated | List relevant appointments |
| `PATCH` | `/api/appointments/{id}/reschedule` | Participant | Move an active booking |
| `DELETE` | `/api/appointments/{id}` | Participant | Cancel and release a slot |
| `GET` | `/api/notifications` | Authenticated | View owned delivery history |
| `POST` | `/api/notifications/appointments/{id}/reminder` | Participant | Schedule a customer reminder |

List endpoints accept Spring pagination parameters such as `page=0&size=20&sort=startAt,asc`. Stored appointment timestamps are UTC `Instant` values.

## Tests and formatting

```powershell
mvn verify
```

`verify` runs the integration tests and checks Java formatting with Spotless. To apply formatting locally:

```powershell
mvn spotless:apply
```

The tests cover authentication validation, duplicate registration, booking conflicts, cancellation and rebooking, atomic rescheduling, notification creation, reminder validation, and notification ownership.

## Production configuration

Set these environment variables when using the `prod` profile:

```text
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:postgresql://host:5432/salon
DB_USERNAME=...
DB_PASSWORD=...
JWT_SECRET=...
MAIL_HOST=...
MAIL_PORT=587
MAIL_USERNAME=...
MAIL_PASSWORD=...
MAIL_FROM=...
```

The production defaults require SMTP authentication and STARTTLS. Swagger is disabled unless `SPRINGDOC_ENABLED=true`. Never commit real credentials or tokens.

## Portfolio demo

See [docs/portfolio-demo.md](docs/portfolio-demo.md) for a short reviewer walkthrough and screenshots.

## Development disclosure

AI-assisted tools were used for parts of code generation, refactoring, documentation, and test creation. The application was manually reviewed and tested by the repository author.
