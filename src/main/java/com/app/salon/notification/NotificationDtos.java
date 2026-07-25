package com.app.salon.notification;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import java.time.Instant;

public final class NotificationDtos {
    private NotificationDtos() {}

    public record ReminderRequest(
            @FutureOrPresent @Schema(
                            description = "When to send the reminder; omit to queue it immediately",
                            example = "2027-01-19T10:00:00Z")
                    Instant scheduledFor) {}

    public record NotificationResponse(
            Long id,
            Long appointmentId,
            NotificationType type,
            NotificationStatus status,
            String recipientEmail,
            String subject,
            String body,
            Instant scheduledFor,
            Instant createdAt,
            Instant sentAt,
            int attempts,
            String lastError) {
        public static NotificationResponse from(EmailNotification n) {
            return new NotificationResponse(
                    n.getId(),
                    n.getAppointment().getId(),
                    n.getType(),
                    n.getStatus(),
                    n.getRecipientEmail(),
                    n.getSubject(),
                    n.getBody(),
                    n.getScheduledFor(),
                    n.getCreatedAt(),
                    n.getSentAt(),
                    n.getAttempts(),
                    n.getLastError());
        }
    }
}
