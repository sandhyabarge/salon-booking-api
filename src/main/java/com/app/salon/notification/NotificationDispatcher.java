package com.app.salon.notification;

import java.time.Instant;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class NotificationDispatcher {
    private final NotificationRepository notifications;
    private final NotificationDeliveryService delivery;

    public NotificationDispatcher(
            NotificationRepository notifications, NotificationDeliveryService delivery) {
        this.notifications = notifications;
        this.delivery = delivery;
    }

    @Scheduled(fixedDelayString = "${app.notifications.delivery-scan-ms:15000}")
    public void deliverPending() {
        notifications
                .findDueIds(NotificationStatus.PENDING, Instant.now(), PageRequest.of(0, 50))
                .forEach(delivery::deliver);
    }
}
