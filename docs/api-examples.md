# API examples

All timestamps use ISO 8601 with an explicit UTC offset. Replace placeholder IDs and tokens with values returned by your local instance.

## Login

```http
POST /api/auth/login
Content-Type: application/json

{
  "email": "customer@example.com",
  "password": "password123"
}
```

## Reschedule an appointment

The new slot must belong to the same provider and service.

```http
PATCH /api/appointments/1/reschedule
Authorization: Bearer REPLACE_WITH_CUSTOMER_TOKEN
Content-Type: application/json

{
  "newSlotId": 2
}
```

## Cancel an appointment

```http
DELETE /api/appointments/1
Authorization: Bearer REPLACE_WITH_CUSTOMER_TOKEN
```

## Schedule a reminder

`scheduledFor` must be in the future and earlier than the appointment start. Omit it to queue the reminder immediately.

```http
POST /api/notifications/appointments/1/reminder
Authorization: Bearer REPLACE_WITH_CUSTOMER_TOKEN
Content-Type: application/json

{
  "scheduledFor": "2027-01-19T10:00:00Z"
}
```

The provider assigned to the appointment may schedule a customer reminder, but only the customer recipient can view or retry that reminder notification.

## View notification history

```http
GET /api/notifications?page=0&size=20&sort=createdAt,desc
Authorization: Bearer REPLACE_WITH_CUSTOMER_TOKEN
```

## Representative error

```json
{
  "type": "about:blank",
  "title": "Conflict",
  "status": 409,
  "detail": "This slot has already been booked",
  "instance": "/api/appointments",
  "timestamp": "2027-01-01T09:00:00Z"
}
```
