# Salon Booking API

A Spring Boot 3 / Java 21 REST backend for salons and other appointment-based small businesses.

## Features

- JWT registration and login with BCrypt password hashing
- `CUSTOMER` and `PROVIDER` authorization
- Provider-owned service catalog, prices, durations, and soft deletion
- Search by text, price range, provider, and active state
- Pageable, sortable service, slot, and appointment responses (maximum page size 100)
- Provider-owned availability with overlap prevention
- Customer booking and customer/provider cancellation
- Double-booking prevention using transactional pessimistic row locks, provider serialization, slot state, and time-overlap checks
- Jakarta Bean Validation and RFC 9457 Problem Details error responses
- OpenAPI JSON and interactive Swagger UI
- H2 development/test database and PostgreSQL Docker deployment
- Integration tests for authentication, validation, double booking, cancellation, and rebooking

## Run

Prerequisites for a local run: JDK 21 and Maven 3.9+.

```bash
mvn spring-boot:run
```

The default profile uses an in-memory H2 database. For the complete PostgreSQL deployment:

```bash
# Use a strong value in any non-local environment.
export JWT_SECRET='replace-with-a-random-secret-of-at-least-32-bytes'
docker compose up --build
```

On PowerShell, use `$env:JWT_SECRET='...'` before `docker compose up --build`.

## API documentation

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI document: <http://localhost:8080/v3/api-docs>
- Health: <http://localhost:8080/actuator/health>

Use **Authorize** in Swagger with the token returned by registration/login. Swagger applies the `Bearer` scheme automatically.

## API overview

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/api/auth/register` | Public | Register as `CUSTOMER` or `PROVIDER` |
| POST | `/api/auth/login` | Public | Obtain a JWT |
| GET | `/api/services` | Public | Search/filter/page services |
| GET | `/api/services/{id}` | Public | Read one service |
| POST/PUT/DELETE | `/api/services[/{id}]` | Provider | Manage owned services |
| GET | `/api/slots` | Public | Find available slots by service/provider/UTC date |
| POST/DELETE | `/api/slots[/{id}]` | Provider | Manage owned availability |
| POST | `/api/appointments` | Customer | Book a slot |
| GET | `/api/appointments` | Authenticated | List own customer/provider appointments |
| GET | `/api/appointments/{id}` | Participant | View an appointment |
| DELETE | `/api/appointments/{id}` | Participant | Cancel and release its slot |

List endpoints accept Spring pagination parameters such as `page=0&size=20&sort=startAt,asc`.

### Example flow

Register a provider:

```bash
curl -X POST http://localhost:8080/api/auth/register \
  -H 'Content-Type: application/json' \
  -d '{"email":"stylist@example.com","password":"password123","displayName":"Sam","role":"PROVIDER"}'
```

With the returned token, create a service and a future UTC slot:

```bash
curl -X POST http://localhost:8080/api/services \
  -H 'Authorization: Bearer PROVIDER_TOKEN' -H 'Content-Type: application/json' \
  -d '{"name":"Haircut","description":"Wash and cut","price":35.00,"durationMinutes":45}'

curl -X POST http://localhost:8080/api/slots \
  -H 'Authorization: Bearer PROVIDER_TOKEN' -H 'Content-Type: application/json' \
  -d '{"serviceId":1,"startAt":"2027-01-20T10:00:00Z"}'
```

Register a customer, then book:

```bash
curl -X POST http://localhost:8080/api/appointments \
  -H 'Authorization: Bearer CUSTOMER_TOKEN' -H 'Content-Type: application/json' \
  -d '{"slotId":1,"notes":"First visit"}'
```

## Test

```bash
mvn test
```

## Production notes

- Replace the example database password and JWT secret; the service refuses JWT secrets shorter than 32 bytes.
- Set `DDL_AUTO=validate` in a mature deployment and introduce Flyway/Liquibase migrations before evolving the schema.
- All stored appointment timestamps are UTC `Instant` values. The slot `date` filter is therefore a UTC calendar date.
- The price is copied into the appointment at booking time, so later service price changes do not alter existing bookings.

=================================================================================================================================
@sbarge
AI-Assisted Development but code review by sbarge and tested manually in local environment and validated.
Codex was used to assist with code generation, refactoring,documentation and test creation.
Docker needs to be installed in local environment and build and deploy application in docker container.

Docker Deployment Instructions:

Dockerfile is well-structured and should work for a Spring Boot application. It:

1. Builds the application with Maven.
2. Uses a smaller JRE image for runtime.
3. Runs as a non-root user.
4. Exposes port 8080.


Deploy on your Windows laptop
1.  Download and install Docker.
    Install Docker Desktop for Windows.
    Start Docker Desktop.
    Wait until it says Engine running.
2.  Open a terminal in your project directory.
    Build and start the containers: docker compose up --build

3. The first build may take several minutes because it needs to download:
Maven dependencies
Java 21 images
PostgreSQL image
4. Test:   http://localhost:8080/swagger-ui/index.html
