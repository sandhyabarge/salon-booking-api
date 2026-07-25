package com.app.salon.notification;

import com.app.salon.appointment.Appointment;
import com.app.salon.user.UserAccount;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "email_notifications",
        indexes = {
            @Index(name = "idx_notification_recipient", columnList = "recipient_id,created_at"),
            @Index(name = "idx_notification_delivery", columnList = "status,scheduled_for"),
            @Index(name = "idx_notification_appointment", columnList = "appointment_id,type")
        })
public class EmailNotification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recipient_id", nullable = false)
    private UserAccount recipient;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "appointment_id", nullable = false)
    private Appointment appointment;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private NotificationType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationStatus status = NotificationStatus.PENDING;

    @Column(nullable = false, length = 320)
    private String recipientEmail;

    @Column(nullable = false, length = 200)
    private String subject;

    @Column(nullable = false, length = 4000)
    private String body;

    @Column(name = "scheduled_for", nullable = false)
    private Instant scheduledFor;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant sentAt;
    private int attempts;

    @Column(length = 1000)
    private String lastError;

    protected EmailNotification() {}

    public EmailNotification(
            UserAccount recipient,
            Appointment appointment,
            NotificationType type,
            String subject,
            String body,
            Instant scheduledFor) {
        this.recipient = recipient;
        this.appointment = appointment;
        this.type = type;
        this.recipientEmail = recipient.getEmail();
        this.subject = subject;
        this.body = body;
        this.scheduledFor = scheduledFor;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getRecipient() {
        return recipient;
    }

    public Appointment getAppointment() {
        return appointment;
    }

    public NotificationType getType() {
        return type;
    }

    public NotificationStatus getStatus() {
        return status;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getSubject() {
        return subject;
    }

    public String getBody() {
        return body;
    }

    public Instant getScheduledFor() {
        return scheduledFor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getSentAt() {
        return sentAt;
    }

    public int getAttempts() {
        return attempts;
    }

    public String getLastError() {
        return lastError;
    }

    public void markSent() {
        status = NotificationStatus.SENT;
        sentAt = Instant.now();
        attempts++;
        lastError = null;
    }

    public void markFailed(String error) {
        status = NotificationStatus.FAILED;
        attempts++;
        lastError = trim(error);
    }

    public void markSkipped(String reason) {
        status = NotificationStatus.SKIPPED;
        lastError = trim(reason);
    }

    public void retry() {
        status = NotificationStatus.PENDING;
        scheduledFor = Instant.now();
        lastError = null;
    }

    public void skip(String reason) {
        if (status == NotificationStatus.PENDING) {
            markSkipped(reason);
        }
    }

    private String trim(String value) {
        if (value == null) return null;
        return value.length() <= 1000 ? value : value.substring(0, 1000);
    }
}
