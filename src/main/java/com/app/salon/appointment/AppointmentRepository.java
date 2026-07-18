package com.app.salon.appointment;

import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment,Long>,JpaSpecificationExecutor<Appointment>{
    @Query("select count(a)>0 from Appointment a where a.provider.id=:providerId and a.status=com.app.salon.appointment.AppointmentStatus.BOOKED and a.startAt<:endAt and a.endAt>:startAt")
    boolean hasActiveOverlap(@Param("providerId")Long providerId,@Param("startAt")Instant startAt,@Param("endAt")Instant endAt);
    @Query("select count(a)>0 from Appointment a where a.provider.id=:providerId and a.id<>:appointmentId and a.status=com.app.salon.appointment.AppointmentStatus.BOOKED and a.startAt<:endAt and a.endAt>:startAt")
    boolean hasActiveOverlapExcluding(@Param("providerId")Long providerId,@Param("appointmentId")Long appointmentId,@Param("startAt")Instant startAt,@Param("endAt")Instant endAt);
    @Lock(LockModeType.PESSIMISTIC_WRITE) @Query("select a from Appointment a where a.id=:id")
    Optional<Appointment> findByIdForUpdate(@Param("id")Long id);
}
