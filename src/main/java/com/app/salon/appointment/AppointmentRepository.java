package com.app.salon.appointment;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository
        extends JpaRepository<Appointment, Long>, JpaSpecificationExecutor<Appointment> {
    @Query(
            "select count(a)>0 from Appointment a where a.provider.id=:providerId and a.status=com.app.salon.appointment.AppointmentStatus.BOOKED and a.startAt<:endAt and a.endAt>:startAt")
    boolean hasActiveOverlap(
            @Param("providerId") Long providerId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt);

    @Query(
            "select count(a)>0 from Appointment a where a.provider.id=:providerId and a.id<>:appointmentId and a.status=com.app.salon.appointment.AppointmentStatus.BOOKED and a.startAt<:endAt and a.endAt>:startAt")
    boolean hasActiveOverlapExcluding(
            @Param("providerId") Long providerId,
            @Param("appointmentId") Long appointmentId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id=:id")
    Optional<Appointment> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select a from Appointment a join fetch a.customer join fetch a.provider join fetch a.service where a.status=com.app.salon.appointment.AppointmentStatus.BOOKED and a.reminderQueuedAt is null and a.startAt>:now and a.startAt<=:dueBefore order by a.startAt")
    List<Appointment> findDueForReminder(
            @Param("now") Instant now, @Param("dueBefore") Instant dueBefore, Pageable pageable);
}
