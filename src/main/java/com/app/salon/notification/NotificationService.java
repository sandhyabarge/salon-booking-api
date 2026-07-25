package com.app.salon.notification;

import static com.app.salon.notification.NotificationDtos.*;

import com.app.salon.appointment.*;
import com.app.salon.common.*;
import com.app.salon.user.UserAccount;
import java.time.Instant;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {
    private final NotificationRepository notifications;
    private final AppointmentRepository appointments;
    private final CurrentUser current;

    public NotificationService(
            NotificationRepository notifications,
            AppointmentRepository appointments,
            CurrentUser current) {
        this.notifications = notifications;
        this.appointments = appointments;
        this.current = current;
    }

    @Transactional
    public void queueLifecycle(Appointment appointment, NotificationType type) {
        String action =
                switch (type) {
                    case BOOKING_CONFIRMATION -> "booked";
                    case CANCELLATION -> "cancelled";
                    case RESCHEDULED -> "rescheduled";
                    case REMINDER -> "reminder";
                };
        String subject = "Appointment " + action + ": " + appointment.getService().getName();
        Instant now = Instant.now();
        notifications.save(
                new EmailNotification(
                        appointment.getCustomer(),
                        appointment,
                        type,
                        subject,
                        body(appointment, appointment.getCustomer(), action),
                        now));
        notifications.save(
                new EmailNotification(
                        appointment.getProvider(),
                        appointment,
                        type,
                        subject,
                        body(appointment, appointment.getProvider(), action),
                        now));
    }

    @Transactional
    public NotificationResponse queueReminder(
            Long appointmentId, ReminderRequest request, Authentication auth) {
        Appointment appointment =
                appointments
                        .findByIdForUpdate(appointmentId)
                        .orElseThrow(() -> new NotFoundException("Appointment not found"));
        UserAccount actor = current.require(auth);
        checkParticipant(appointment, actor);
        if (appointment.getStatus() != AppointmentStatus.BOOKED)
            throw new ConflictException("Only booked appointments can receive reminders");
        Instant when = request.scheduledFor() == null ? Instant.now() : request.scheduledFor();
        if (!when.isBefore(appointment.getStartAt()))
            throw new BadRequestException(
                    "Reminder must be scheduled before the appointment starts");
        notifications.skipPending(appointmentId, true, "Replaced by a newly scheduled reminder");
        appointment.markReminderQueued();
        return NotificationResponse.from(queueCustomerReminder(appointment, when));
    }

    @Transactional
    public EmailNotification queueCustomerReminder(Appointment appointment, Instant scheduledFor) {
        String subject = "Appointment reminder: " + appointment.getService().getName();
        return notifications.save(
                new EmailNotification(
                        appointment.getCustomer(),
                        appointment,
                        NotificationType.REMINDER,
                        subject,
                        body(appointment, appointment.getCustomer(), "coming up"),
                        scheduledFor));
    }

    @Transactional
    public void skipPending(Long appointmentId, boolean remindersOnly, String reason) {
        notifications.skipPending(appointmentId, remindersOnly, reason);
    }

    @Transactional(readOnly = true)
    public Page<NotificationResponse> list(
            NotificationStatus status,
            NotificationType type,
            Authentication auth,
            Pageable pageable) {
        UserAccount user = current.require(auth);
        Specification<EmailNotification> spec =
                (root, q, cb) -> cb.equal(root.get("recipient").get("id"), user.getId());
        if (status != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        if (type != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("type"), type));
        return notifications.findAll(spec, pageable).map(NotificationResponse::from);
    }

    @Transactional(readOnly = true)
    public NotificationResponse get(Long id, Authentication auth) {
        EmailNotification n =
                notifications
                        .findById(id)
                        .orElseThrow(() -> new NotFoundException("Notification not found"));
        own(n, current.require(auth));
        return NotificationResponse.from(n);
    }

    @Transactional
    public NotificationResponse retry(Long id, Authentication auth) {
        EmailNotification n =
                notifications
                        .findByIdForUpdate(id)
                        .orElseThrow(() -> new NotFoundException("Notification not found"));
        own(n, current.require(auth));
        if (n.getStatus() == NotificationStatus.SENT)
            throw new ConflictException("A sent notification cannot be retried");
        if (n.getStatus() == NotificationStatus.PENDING)
            throw new ConflictException("Notification is already pending");
        n.retry();
        return NotificationResponse.from(n);
    }

    private String body(Appointment a, UserAccount recipient, String action) {
        return "Hello "
                + recipient.getDisplayName()
                + ",\n\nYour appointment has been "
                + action
                + ".\nService: "
                + a.getService().getName()
                + "\nCustomer: "
                + a.getCustomer().getDisplayName()
                + "\nProvider: "
                + a.getProvider().getDisplayName()
                + "\nStarts: "
                + a.getStartAt()
                + "\nEnds: "
                + a.getEndAt()
                + "\nPrice: "
                + a.getPrice()
                + "\n\nSalon Booking";
    }

    private void own(EmailNotification n, UserAccount u) {
        if (!n.getRecipient().getId().equals(u.getId()))
            throw new ForbiddenException("You cannot access this notification");
    }

    private void checkParticipant(Appointment a, UserAccount u) {
        if (!a.getCustomer().getId().equals(u.getId())
                && !a.getProvider().getId().equals(u.getId()))
            throw new ForbiddenException("You cannot manage reminders for this appointment");
    }
}
