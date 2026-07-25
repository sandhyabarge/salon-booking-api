package com.app.salon.notification;

import com.app.salon.appointment.*;
import java.time.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(
        name = "app.notifications.scheduling-enabled",
        havingValue = "true",
        matchIfMissing = true)
public class ReminderScheduler {
    private final AppointmentRepository appointments;
    private final NotificationService notifications;
    private final long hoursBefore;

    public ReminderScheduler(
            AppointmentRepository appointments,
            NotificationService notifications,
            @Value("${app.notifications.reminder-hours-before:24}") long hoursBefore) {
        this.appointments = appointments;
        this.notifications = notifications;
        this.hoursBefore = hoursBefore;
    }

    @Scheduled(fixedDelayString = "${app.notifications.reminder-scan-ms:60000}")
    @Transactional
    public void queueDueReminders() {
        Instant now = Instant.now();
        appointments
                .findDueForReminder(
                        now, now.plus(Duration.ofHours(hoursBefore)), PageRequest.of(0, 100))
                .forEach(
                        a -> {
                            notifications.queueCustomerReminder(a, now);
                            a.markReminderQueued();
                        });
    }
}
