package com.app.salon.notification;

import static com.app.salon.notification.NotificationDtos.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
@Tag(
        name = "Email notifications",
        description = "View delivery history, schedule reminders, and retry failed email delivery")
public class NotificationController {
    private final NotificationService notifications;

    public NotificationController(NotificationService notifications) {
        this.notifications = notifications;
    }

    @GetMapping
    @Operation(summary = "View my email notifications")
    public Page<NotificationResponse> list(
            @RequestParam(required = false) NotificationStatus status,
            @RequestParam(required = false) NotificationType type,
            @ParameterObject
                    @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
                    Pageable pageable,
            Authentication auth) {
        return notifications.list(status, type, auth, pageable);
    }

    @GetMapping("/{id}")
    @Operation(summary = "View one email notification")
    public NotificationResponse get(@PathVariable Long id, Authentication auth) {
        return notifications.get(id, auth);
    }

    @PostMapping("/{id}/retry")
    @Operation(summary = "Retry failed or skipped email delivery")
    public ResponseEntity<NotificationResponse> retry(@PathVariable Long id, Authentication auth) {
        return ResponseEntity.accepted().body(notifications.retry(id, auth));
    }

    @PostMapping("/appointments/{appointmentId}/reminder")
    @Operation(
            summary = "Schedule an appointment reminder",
            description =
                    "Queues an email reminder for the appointment customer. Omit scheduledFor to send it on the next delivery scan.")
    public ResponseEntity<NotificationResponse> reminder(
            @PathVariable Long appointmentId,
            @Valid @RequestBody ReminderRequest request,
            Authentication auth) {
        return ResponseEntity.accepted()
                .body(notifications.queueReminder(appointmentId, request, auth));
    }
}
