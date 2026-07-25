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
- Durable email confirmation, cancellation, rescheduling, and reminder notifications
- Automated 24-hour reminders with delivery history and retry APIs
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

## Environment configuration

Spring uses the `dev` profile by default. Configuration is split across:

- `application.yml` for settings shared by every environment
- `application-dev.yml` for local H2, Mailpit, and development defaults
- `application-prod.yml` for PostgreSQL and authenticated SMTP settings

To test email locally, start Mailpit and the API:

```powershell
docker compose up -d mailpit
mvn spring-boot:run
```

Mailpit accepts SMTP on `localhost:1025`; its inbox is available at <http://localhost:8025>. The checked-in `.env.example` documents all email settings without containing credentials. Spring Boot does not automatically read `.env` when launched directly, so keep the development defaults or load any overrides into your shell.

For production, set `SPRING_PROFILES_ACTIVE=prod` and provide `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `JWT_SECRET`, `MAIL_HOST`, `MAIL_USERNAME`, `MAIL_PASSWORD`, and `MAIL_FROM`. The production profile defaults to SMTP port `587`, authentication, and required STARTTLS. Do not put real credentials in an application YAML file or commit them to Git.

## API documentation

- Swagger UI: <http://localhost:8080/swagger-ui.html>
- OpenAPI document: <http://localhost:8080/v3/api-docs>
- Health: <http://localhost:8080/actuator/health>
- Local email inbox when using Docker: <http://localhost:8025>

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
| GET | `/api/notifications` | Authenticated | View own email delivery history |
| GET | `/api/notifications/{id}` | Recipient | View one notification |
| POST | `/api/notifications/{id}/retry` | Recipient | Retry failed or skipped delivery |
| POST | `/api/notifications/appointments/{id}/reminder` | Participant | Schedule a customer reminder |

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

Schedule an immediate reminder (use a future `scheduledFor` value to delay it):

```bash
curl -X POST http://localhost:8080/api/notifications/appointments/1/reminder \
  -H 'Authorization: Bearer CUSTOMER_TOKEN' -H 'Content-Type: application/json' \
  -d '{}'
```

Docker Compose starts Mailpit and enables email delivery automatically. Open <http://localhost:8025> to inspect captured messages.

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
4. Start Mail server for local testing :  docker run --rm -p 1025:1025 -p 8025:8025 axllent/mailpit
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

========================================


============================================================================================
SAMPLE REQUEST RESPONSES

====================================================================================================================================

Register as PROVIDER or CUSTOMER
http://localhost:8080/api/auth/register
{
"email": "sandhya.barge06@gmail.com",
"password": "password123",
"displayName": "Sandhya Barge",
"role": "PROVIDER"
}

Requests


{
"email": "barge.nilesh@gmail.com",
"password": "password456",
"displayName": "Nilesh Barge",
"role": "CUSTOMER"
}


Login as a PROVIDER and get Token to use APIs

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
USE AUTH TOKEN TO CALL APIs. SWAGGER UI is used for TESTING
====================================================================================================================================

CREATE SERVICE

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

View all services (GET parameters are optional)

http://localhost:8080/api/services?page=0&size=20&sort=name%2CASC


{
"content": [
{
"id": 1,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "HairColor",
"description": "Wash and color",
"price": 1000,
"durationMinutes": 60,
"active": true
},
{
"id": 2,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "Haircut",
"description": "Wash, haircut and styling",
"price": 500,
"durationMinutes": 45,
"active": true
}
],
"pageable": {
"pageNumber": 0,
"pageSize": 20,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"offset": 0,
"paged": true,
"unpaged": false
},
"last": true,
"totalPages": 1,
"totalElements": 2,
"first": true,
"size": 20,
"number": 0,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"numberOfElements": 2,
"empty": false
}

====================================================================================================================================
====================================================================================================================================
Update service
http://localhost:8080/api/services/1

Response
{
"name": "Hair Cut,wash and blow dry",
"description": "Hair Cut,wash and blow dry",
"price": 600,
"durationMinutes": 45,
"active": true
}
Response 200
{
"id": 1,
"providerId": 1,
"providerName": "Sandhya Barge",
"name": "Hair Cut,wash and blow dry",
"description": "Hair Cut,wash and blow dry",
"price": 600,
"durationMinutes": 45,
"active": true
}
====================================================================================================================================
====================================================================================================================================
Delete Service by Id
http://localhost:8080/api/services/2

Response 204

====================================================================================================================================
====================================================================================================================================
Create Slot
Request1
{
"serviceId": 1,
"startAt": "2026-08-20T10:00:00Z"
}

Request2
{
"serviceId": 1,
"startAt": "2027-01-01T08:20:03.994Z"
}
Request3
{
"serviceId": 2,
"startAt": "2027-02-02T08:20:03.994Z"
}

Response 201
{
"id": 1,
"serviceId": 1,
"serviceName": "Hair Cut,wash and blow dry",
"providerId": 1,
"providerName": "Sandhya Barge",
"startAt": "2027-01-01T08:20:03.994Z",
"endAt": "2027-01-01T09:05:03.994Z",
"available": true
}
{
"id": 2,
"serviceId": 2,
"serviceName": "Haircut",
"providerId": 1,
"providerName": "Sandhya Barge",
"startAt": "2027-02-02T08:20:03.994Z",
"endAt": "2027-02-02T09:05:03.994Z",
"available": true
}
{
"id": 3,
"serviceId": 1,
"serviceName": "HairColor",
"providerId": 1,
"providerName": "Sandhya Barge",
"startAt": "2026-08-20T10:00:00Z",
"endAt": "2026-08-20T11:00:00Z",
"available": true
}
====================================================================================================================================
====================================================================================================================================
Get All slots
http://localhost:8080/api/slots?page=0&size=20&sort=startAt%2CASC
By default, /api/slots only returns slots:
Belonging to provider 1
Not already booked
Starting after the current time
Starting within the next 90 days

{
"content": [
{
"id": 3,
"serviceId": 1,
"serviceName": "HairColor",
"providerId": 1,
"providerName": "Sandhya Barge",
"startAt": "2026-08-20T10:00:00Z",
"endAt": "2026-08-20T11:00:00Z",
"available": true
}
],
"pageable": {
"pageNumber": 0,
"pageSize": 20,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"offset": 0,
"paged": true,
"unpaged": false
},
"last": true,
"totalPages": 1,
"totalElements": 1,
"size": 20,
"number": 0,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"numberOfElements": 1,
"first": true,
"empty": false
}
====================================================================================================================================
====================================================================================================================================
Book Appointments but logged in as a PROVIDER. Only customer can book appointments.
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

=====================================================================================
=====================================================================================

1.Register as Customer
   {
   "email": "barge.nilesh@gmail.com",
   "password": "passwd456",
   "displayName": "Nilesh Barge",
   "role": "CUSTOMER"
   }
2. Login with email and password used in registration.Use token in response to login
3. Book appointment: http://localhost:8080/api/appointments
4. Request:
   {
   "slotId": 1,
   "notes": "Visit for Haircut"
   }
Response 201 
{
   "id": 1,
   "customerId": 2,
   "customerName": "Nilesh Barge",
   "providerId": 1,
   "providerName": "Sandhya Barge",
   "serviceId": 1,
   "serviceName": "HairCut",
   "slotId": 1,
   "startAt": "2027-01-01T06:25:10.619Z",
   "endAt": "2027-01-01T06:55:10.619Z",
   "price": 500,
   "notes": "Visit for Haircut",
   "status": "BOOKED",
   "createdAt": "2026-07-16T06:32:57.060445100Z"
   }

=====================================================================================
=====================================================================================
Reschedule appointment to same slot (conflict)

http://localhost:8080/api/appointments/1/reschedule

Request
{
"newSlotId": 1
}

Response:
{
"type": "about:blank",
"title": "Conflict",
"status": 409,
"detail": "Appointment is already scheduled in this slot",
"instance": "/api/appointments/1/reschedule",
"timestamp": "2026-07-16T08:31:31.569383600Z"
}  

Changing appointment to new slot which does not exist
Request 2
{
"newSlotId": 2
}
Response:
'{
"type": "about:blank",
"title": "Not Found",
"status": 404,
"detail": "New availability slot not found",
"instance": "/api/appointments/1/reschedule",
"timestamp": "2026-07-16T08:33:04.102931900Z"
}'

============================================================================================
=====================================================================================

Login with PROVIDER and make new slot
http://localhost:8080/api/slots

Request
{
"serviceId": 1,
"startAt": "2027-02-02T08:20:03.994Z"
}

Response
{
"id": 2,
"serviceId": 1,
"serviceName": "Hair Cut,wash and blow dry",
"providerId": 1,
"providerName": "Sandhya Barge",
"startAt": "2027-02-02T08:20:03.994Z",
"endAt": "2027-02-02T09:05:03.994Z",
"available": true
}

Login with CUSTOMER and reschedule appointment
http://localhost:8080/api/appointments/1/reschedule
Request
{
"newSlotId": 2

}
Response 200
{
"id": 1,
"customerId": 2,
"customerName": "Nilesh Barge",
"providerId": 1,
"providerName": "Sandhya Barge",
"serviceId": 1,
"serviceName": "Hair Cut,wash and blow dry",
"slotId": 2,
"startAt": "2027-02-02T08:20:03.994Z",
"endAt": "2027-02-02T09:05:03.994Z",
"price": 600,
"notes": "string",
"status": "BOOKED",
"createdAt": "2026-07-16T08:30:15.384721Z",
"rescheduledAt": "2026-07-16T08:43:04.899734800Z"
}
=====================================================================================
=====================================================================================
Delete Appointment
http://localhost:8080/api/appointments/1
Response
{
"id": 1,
"customerId": 2,
"customerName": "Nilesh Barge",
"providerId": 1,
"providerName": "Sandhya Barge",
"serviceId": 1,
"serviceName": "Hair Cut,wash and blow dry",
"slotId": 2,
"startAt": "2027-02-02T08:20:03.994Z",
"endAt": "2027-02-02T09:05:03.994Z",
"price": 600,
"notes": "string",
"status": "CANCELLED",
"createdAt": "2026-07-16T08:30:15.384721Z",
"rescheduledAt": "2026-07-16T08:43:04.899735Z",
"cancelledAt": "2026-07-16T08:45:50.344492300Z"
}

=====================================================================================
=====================================================================================
Send email for reminder
http://localhost:8080/api/notifications/appointments/1/reminder

Request
{
"scheduledFor": "2026-07-25T10:00:00Z"  // Use timestamp beofre a day of appintment time
}

Response
{
"id": 5,
"appointmentId": 1,
"type": "REMINDER",
"status": "PENDING",
"recipientEmail": "barge.nilesh@gmail.com",
"subject": "Appointment reminder: HairColor",
"body": "Hello Nilesh Barge,\n\nYour appointment has been coming up.\nService: HairColor\nCustomer: Nilesh Barge\nProvider: Sandhya Barge\nStarts: 2026-08-20T10:00:00Z\nEnds: 2026-08-20T11:00:00Z\nPrice: 1000.00\n\nSalon Booking",
"scheduledFor": "2026-07-25T10:00:00Z",
"createdAt": "2026-07-24T12:35:17.899057500Z",
"attempts": 0
}
=====================================================================================
=====================================================================================
Email Notifications API
http://localhost:8080/api/notifications?page=0&size=20&sort=createdAt%2CDESC

{
"content": [
{
"id": 4,
"appointmentId": 2,
"type": "BOOKING_CONFIRMATION",
"status": "SENT",
"recipientEmail": "sandhya.barge06@gmail.com",
"subject": "Appointment booked: HairColor",
"body": "Hello Sandhya Barge,\n\nYour appointment has been booked.\nService: HairColor\nCustomer: Nilesh Barge\nProvider: Sandhya Barge\nStarts: 2026-07-26T10:00:00Z\nEnds: 2026-07-26T11:00:00Z\nPrice: 1000.00\n\nSalon Booking",
"scheduledFor": "2026-07-25T02:25:06.188369Z",
"createdAt": "2026-07-25T02:25:06.195366Z",
"sentAt": "2026-07-25T02:25:17.539886Z",
"attempts": 1
},
{
"id": 2,
"appointmentId": 1,
"type": "BOOKING_CONFIRMATION",
"status": "SENT",
"recipientEmail": "sandhya.barge06@gmail.com",
"subject": "Appointment booked: HairColor",
"body": "Hello Sandhya Barge,\n\nYour appointment has been booked.\nService: HairColor\nCustomer: Nilesh Barge\nProvider: Sandhya Barge\nStarts: 2026-08-20T10:00:00Z\nEnds: 2026-08-20T11:00:00Z\nPrice: 1000.00\n\nSalon Booking",
"scheduledFor": "2026-07-25T02:24:47.564002Z",
"createdAt": "2026-07-25T02:24:47.587999Z",
"sentAt": "2026-07-25T02:25:02.452808Z",
"attempts": 1
}
],
"pageable": {
"pageNumber": 0,
"pageSize": 20,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"offset": 0,
"paged": true,
"unpaged": false
},
"totalPages": 1,
"totalElements": 2,
"last": true,
"size": 20,
"number": 0,
"sort": {
"empty": false,
"sorted": true,
"unsorted": false
},
"numberOfElements": 2,
"first": true,
"empty": false
}

Verify sent emails http://localhost:8025
=====================================================================================
=====================================================================================
View Notification by id
http://localhost:8080/api/notifications/2
Response
{
"id": 2,
"appointmentId": 1,
"type": "BOOKING_CONFIRMATION",
"status": "SENT",
"recipientEmail": "sandhya.barge06@gmail.com",
"subject": "Appointment booked: HairColor",
"body": "Hello Sandhya Barge,\n\nYour appointment has been booked.\nService: HairColor\nCustomer: Nilesh Barge\nProvider: Sandhya Barge\nStarts: 2026-08-20T10:00:00Z\nEnds: 2026-08-20T11:00:00Z\nPrice: 1000.00\n\nSalon Booking",
"scheduledFor": "2026-07-25T02:24:47.564002Z",
"createdAt": "2026-07-25T02:24:47.587999Z",
"sentAt": "2026-07-25T02:25:02.452808Z",
"attempts": 1
}