# Salon Booking API

A Spring Boot 3 / Java 21 REST backend for salons and other appointment-based small businesses.

## Features

- JWT registration and login with BCrypt password hashing
- `CUSTOMER` and `PROVIDER` authorization
- Provider-owned service catalog, prices, durations, and soft deletion
- Search by text, price range, provider, and active state
- Pageable, sortable service, slot, and appointment responses (maximum page size 100)
- Provider-owned availability with overlap prevention
- Customer booking plus customer/provider cancellation and rescheduling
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
| PATCH | `/api/appointments/{id}/reschedule` | Participant | Move a booking to another available slot for the same service/provider |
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

Reschedule an active appointment to another available slot belonging to the same service and provider:

```bash
curl -X PATCH http://localhost:8080/api/appointments/1/reschedule \
  -H 'Authorization: Bearer CUSTOMER_TOKEN' -H 'Content-Type: application/json' \
  -d '{"newSlotId":2}'
```

The operation is atomic: the old slot is released only when the new slot is successfully reserved. A cancelled appointment cannot be rescheduled.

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

=================================================================================================
==================== @sbarge:LOCAL TESTING     =============================================================================
=================================================================================================

====================================================================================================================================
https://github.com/sandhyabarge/salon-booking-api.git
@sbarge: SALON APPLICATION TESTING

====================================================================================================================================
Use swagger UI for Testing
Web Url
http://localhost:8080/swagger-ui/index.html#

====================================================================================================================================
SAMPLE REQUEST RESPONSES

====================================================================================================================================

Register as PROVIDER or CUSTOMER
http://localhost:8080/api/auth/register

Requests
{
"email": "sandhya.barge06@gmail.com",
"password": "password123",
"displayName": "Sandhya Barge",
"role": "PROVIDER"
}


{
"email": "barge.nilesh@gmail.com",
"password": "password456",
"displayName": "Nilesh Barge",
"role": "CUSTOMER"
}


Get Token to use APIs

http://localhost:8080/api/auth/login


{
"email": "sandhya.barge06@gmail.com",
"password": "password123"
}

{
"token": "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJzYW5kaHlhLmJhcmdlMDZAZ21haWwuY29tIiwicm9sZSI6IlBST1ZJREVSIiwiaWF0IjoxNzgzOTI3NjY4LCJleHAiOjE3ODQwMTQwNjh9.B-aXlxIteNUZrgCUht2D9LGC0cnR7BB1teDy-sQy7X0",
"tokenType": "Bearer",
"expiresInMs": 86400000,
"user": {
"id": 1,
"email": "sandhya.barge06@gmail.com",
"displayName": "Sandhya Barge",
"role": "PROVIDER"
}
}

====================================================================================================================================
====================================================================================================================================



POST http://localhost:8080/api/services
Request1
{
"name": "HairColor",
"description": "Wash and color",
"price": 1000.00,
"durationMinutes": 60,
"active": true
}

Request2
{
"name": "Haircut",
"description": "Wash, haircut and styling",
"price": 500.00,
"durationMinutes": 45,
"active": true
}



Response
{
"id": 2,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "HairColor",
"description": "Wash and color",
"price": 1000,
"durationMinutes": 60,
"active": true
}

====================================================================================================================================
====================================================================================================================================

Get Service by ID
http://localhost:8080/api/services/2

Response
{
"id": 2,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "Hair Cut",
"description": "Hair Cut and wash",
"price": 500,
"durationMinutes": 60,
"active": true
}

====================================================================================================================================
====================================================================================================================================


{
"email": "sandhya.barge06@gmail.com",
"password": "password123",
"displayName": "Sandhya Barge",
"role": "PROVIDER"
}


====================================================================================================================================
====================================================================================================================================


Create Slot
{
"serviceId": 1,
"startAt": "2027-01-01T08:20:03.994Z"
}


Response 201

====================================================================================================================================
====================================================================================================================================
Get Services
Request http://localhost:8080/api/services/2

{
"id": 2,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "HairColor",
"description": "Wash and color",
"price": 1000,
"durationMinutes": 60,
"active": true
}

Response
{
"id": 2,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "HairColor",
"description": "Wash and color",
"price": 1000,
"durationMinutes": 60,
"active": true
}

====================================================================================================================================
====================================================================================================================================
Book Appointments but logged in as a PROVIDER
http://localhost:8080/api/appointments

{
"slotId": 1,
"notes": "First visit"
}

Response 403
{
"type": "about:blank",
"title": "Forbidden",
"status": 403,
"detail": "Only customers can book appointments",
"instance": "/api/appointments",
"timestamp": "2026-07-13T08:45:48.340219400Z"

====================================================================================================================================
====================================================================================================================================

Book Appointments but logged in as a CUSTOMER
http://localhost:8080/api/appointments

{
"slotId": 1,
"notes": "First visit"
}

Response 201
{
"id": 1,
"customerId": 2,
"customerName": "Nilesh Barge",
"providerId": 1,
"providerName": "Sandhya Barge",
"serviceId": 1,
"serviceName": "Haircut",
"slotId": 1,
"startAt": "2027-01-01T08:20:03.994Z",
"endAt": "2027-01-01T09:05:03.994Z",
"price": 500,
"notes": "First visit",
"status": "BOOKED",
"createdAt": "2026-07-13T08:52:03.249714800Z"
}

====================================================================================================================================
====================================================================================================================================

Duplicate Registration
Request
{
"email": "sandhya.barge06@gmail.com",
"password": "password123",
"displayName": "Sandhya Barge",
"role": "PROVIDER"
}


Response 409
{
"type": "about:blank",
"title": "Conflict",
"status": 409,
"detail": "Email is already registered",
"instance": "/api/auth/register",
"timestamp": "2026-07-14T06:15:22.865686100Z"
}
