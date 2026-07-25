package com.app.salon.slot;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.*;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AvailabilitySlotRepository extends JpaRepository<AvailabilitySlot, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(
            "select s from AvailabilitySlot s join fetch s.provider join fetch s.service where s.id=:id")
    Optional<AvailabilitySlot> findByIdForUpdate(@Param("id") Long id);

    @Query(
            "select count(s)>0 from AvailabilitySlot s where s.provider.id=:providerId and s.startAt<:endAt and s.endAt>:startAt")
    boolean hasOverlap(
            @Param("providerId") Long providerId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt);

    @Query(
            "select s from AvailabilitySlot s where (:serviceId is null or s.service.id=:serviceId) and (:providerId is null or s.provider.id=:providerId) and s.booked=false and s.startAt>=:from and s.startAt<:to")
    Page<AvailabilitySlot> findAvailable(
            @Param("serviceId") Long serviceId,
            @Param("providerId") Long providerId,
            @Param("from") Instant from,
            @Param("to") Instant to,
            Pageable pageable);
}
