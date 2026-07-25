package com.app.salon.notification;

import java.time.Instant;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class NotificationDeliveryService {
    private final NotificationRepository notifications;
    private final JavaMailSender mail;
    private final boolean enabled;
    private final String from;

    public NotificationDeliveryService(
            NotificationRepository notifications,
            JavaMailSender mail,
            @Value("${app.notifications.email-enabled:false}") boolean enabled,
            @Value("${app.notifications.from:no-reply@salon.local}") String from) {
        this.notifications = notifications;
        this.mail = mail;
        this.enabled = enabled;
        this.from = from;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void deliver(Long id) {
        EmailNotification notification = notifications.findByIdForUpdate(id).orElse(null);
        if (notification == null
                || notification.getStatus() != NotificationStatus.PENDING
                || notification.getScheduledFor().isAfter(Instant.now())) return;
        if (!enabled) {
            notification.markSkipped(
                    "Email delivery is disabled; set EMAIL_ENABLED=true and configure SMTP");
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(notification.getRecipientEmail());
            message.setSubject(notification.getSubject());
            message.setText(notification.getBody());
            mail.send(message);
            notification.markSent();
        } catch (Exception ex) {
            notification.markFailed(
                    ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage());
        }
    }
}
