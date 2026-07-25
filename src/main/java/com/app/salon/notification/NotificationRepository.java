package com.app.salon.notification;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository
        extends JpaRepository<EmailNotification, Long>,
                JpaSpecificationExecutor<EmailNotification> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select n from EmailNotification n where n.id=:id")
    Optional<EmailNotification> findByIdForUpdate(@Param("id") Long id);

    @Query(
            "select n.id from EmailNotification n where n.status=:status and n.scheduledFor<=:now order by n.scheduledFor")
    List<Long> findDueIds(
            @Param("status") NotificationStatus status,
            @Param("now") Instant now,
            Pageable pageable);

    @Modifying
    @Query(
            "update EmailNotification n set n.status=com.app.salon.notification.NotificationStatus.SKIPPED,n.lastError=:reason where n.appointment.id=:appointmentId and n.status=com.app.salon.notification.NotificationStatus.PENDING and (:remindersOnly=false or n.type=com.app.salon.notification.NotificationType.REMINDER)")
    int skipPending(
            @Param("appointmentId") Long appointmentId,
            @Param("remindersOnly") boolean remindersOnly,
            @Param("reason") String reason);
}
