CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(320) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(120) NOT NULL,
    role VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE business_services (
    id BIGSERIAL PRIMARY KEY,
    provider_id BIGINT NOT NULL REFERENCES users(id),
    name VARCHAR(120) NOT NULL,
    description VARCHAR(1000) NOT NULL,
    price NUMERIC(10, 2) NOT NULL,
    duration_minutes INTEGER NOT NULL,
    active BOOLEAN NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);

CREATE TABLE availability_slots (
    id BIGSERIAL PRIMARY KEY,
    provider_id BIGINT NOT NULL REFERENCES users(id),
    service_id BIGINT NOT NULL REFERENCES business_services(id),
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    booked BOOLEAN NOT NULL,
    CONSTRAINT uk_provider_slot UNIQUE (provider_id, start_at, end_at)
);

CREATE TABLE appointments (
    id BIGSERIAL PRIMARY KEY,
    customer_id BIGINT NOT NULL REFERENCES users(id),
    provider_id BIGINT NOT NULL REFERENCES users(id),
    service_id BIGINT NOT NULL REFERENCES business_services(id),
    slot_id BIGINT NOT NULL REFERENCES availability_slots(id),
    start_at TIMESTAMPTZ NOT NULL,
    end_at TIMESTAMPTZ NOT NULL,
    price NUMERIC(10, 2) NOT NULL,
    notes VARCHAR(500),
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    rescheduled_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    reminder_queued_at TIMESTAMPTZ
);

CREATE TABLE email_notifications (
    id BIGSERIAL PRIMARY KEY,
    recipient_id BIGINT NOT NULL REFERENCES users(id),
    appointment_id BIGINT NOT NULL REFERENCES appointments(id),
    type VARCHAR(40) NOT NULL,
    status VARCHAR(20) NOT NULL,
    recipient_email VARCHAR(320) NOT NULL,
    subject VARCHAR(200) NOT NULL,
    body VARCHAR(4000) NOT NULL,
    scheduled_for TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ,
    attempts INTEGER NOT NULL,
    last_error VARCHAR(1000)
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_service_provider ON business_services(provider_id);
CREATE INDEX idx_service_name ON business_services(name);
CREATE INDEX idx_slot_provider_time ON availability_slots(provider_id, start_at, end_at);
CREATE INDEX idx_slot_service_time ON availability_slots(service_id, start_at);
CREATE INDEX idx_appointment_customer ON appointments(customer_id, status);
CREATE INDEX idx_appointment_provider_time ON appointments(provider_id, start_at, end_at, status);
CREATE INDEX idx_notification_recipient ON email_notifications(recipient_id, created_at);
CREATE INDEX idx_notification_delivery ON email_notifications(status, scheduled_for);
CREATE INDEX idx_notification_appointment ON email_notifications(appointment_id, type);
