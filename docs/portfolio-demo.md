# Portfolio demo

This walkthrough lets a client evaluate the project in about two minutes. It demonstrates the complete path from deployment to a confirmed appointment notification.

## Demonstrated workflow

1. Start PostgreSQL, Mailpit, and the API with `docker compose up --build`.
2. Open Swagger UI and register a provider.
3. Authorize as the provider and create a salon service.
4. Create a future availability slot for that service.
5. Register and authorize a customer.
6. Book the available slot and receive a `201 Created` response.
7. Confirm that the booking email was captured by Mailpit.
8. Schedule a reminder before the appointment start time.
9. Demonstrate validation and authorization errors, such as duplicate registration and attempts to access another recipient's notification.

## Deployment and API documentation

The complete development environment runs as Docker containers, including PostgreSQL and the local Mailpit SMTP server.

![Docker Compose deployment](salon-app-docker-snapshot.png)

Swagger UI documents the available routes and supports authenticated API testing with JWT bearer tokens.

![Swagger UI](swagger-UI-snapshot.png)

## Provider workflow

The workflow begins by registering a provider. A successful response returns the provider profile and a JWT used to authorize protected operations.

![Successful provider registration](Register%20Provider.png)

An authenticated provider can create services with a name, description, price, duration, and active status.

![Successful service creation](Create%20Service.png)

The provider can then publish availability for a future appointment time. The API calculates the end time from the service duration and prevents overlapping availability.

![Successful availability creation](Create%20Slot.png)

## Customer booking workflow

Customers register separately and receive the `CUSTOMER` role. Role separation prevents providers from booking appointments and prevents customers from managing provider-owned services.

![Successful customer registration](Register%20Customer.png)

An authenticated customer can reserve an available slot. The response captures the customer, provider, service, scheduled times, agreed price, notes, and booking status.

![Successful appointment booking](Book%20Slot.png)

The booking operation is transactional. A concurrent attempt to reserve the same slot returns `409 Conflict`, while cancelling an appointment releases the slot for future booking.

The API also returns structured conflict responses for business-rule violations. This example shows duplicate email registration being rejected.

![Duplicate registration conflict](Conflict%20Email%20Already%20Registered.png)

## Notification workflow

Booking, cancellation, rescheduling, and reminder events create durable notification records. A scheduled dispatcher delivers pending messages through SMTP and records their status and attempt count.

Customers and assigned providers can schedule a customer reminder before the appointment starts. The API returns a durable `PENDING` notification record for asynchronous delivery.

![Scheduled appointment reminder](Send%20Reminder.png)

Mailpit captures development email locally so notification delivery can be demonstrated without contacting a real mail service.

![Booking confirmation captured by Mailpit](Email%20Notification%20Snapshot.png)

## Security and validation demonstrated

- JWT authentication with BCrypt password hashing
- Separate `CUSTOMER` and `PROVIDER` permissions
- Provider ownership checks for services and availability
- Appointment participant checks
- Notification recipient checks
- Request validation with RFC 9457 Problem Details responses
- Duplicate registration detection
- Reminder timestamps validated against appointment start times

## Screenshot publication checklist

The registration, duplicate-email, reminder, and Mailpit screenshots currently contain personal email addresses or complete JWT values. They are included above to document the complete workflow, but should be recaptured with accounts such as `provider@example.com` and `customer@example.com`, with bearer tokens outside the visible area, before this page is published:

- `Register Provider.png`
- `Register Customer.png`
- `Conflict Email Already Registered.png`
- `Send Reminder.png`
- `Email Notification Snapshot.png`

The booking screenshot also includes browser bookmark names. For the cleanest presentation, recapture it in a private browser window or crop the browser toolbar before uploading it to Upwork.

## Suggested Upwork description

**Secure Salon Booking REST API — Java, Spring Boot, PostgreSQL**

Designed and built a containerized booking backend for appointment-based businesses. Implemented JWT authentication, customer/provider permissions, transactional scheduling, double-booking prevention, atomic rescheduling, automated email reminders, OpenAPI documentation, Flyway migrations, and integration tests. The Docker Compose environment includes PostgreSQL and Mailpit for reproducible local demonstrations.
