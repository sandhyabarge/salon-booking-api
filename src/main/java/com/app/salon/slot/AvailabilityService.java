package com.app.salon.slot;

import static com.app.salon.slot.SlotDtos.*;

import com.app.salon.common.*;
import com.app.salon.common.ConflictException;
import com.app.salon.common.CurrentUser;
import com.app.salon.common.ForbiddenException;
import com.app.salon.common.NotFoundException;
import com.app.salon.service.*;
import com.app.salon.service.BusinessService;
import com.app.salon.service.BusinessServiceRepository;
import com.app.salon.user.*;
import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import java.time.*;
import org.springframework.data.domain.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AvailabilityService {
    private final AvailabilitySlotRepository slots;
    private final BusinessServiceRepository services;
    private final CurrentUser current;
    private final UserRepository users;

    public AvailabilityService(
            AvailabilitySlotRepository slots,
            BusinessServiceRepository services,
            CurrentUser current,
            UserRepository users) {
        this.slots = slots;
        this.services = services;
        this.current = current;
        this.users = users;
    }

    @Transactional
    public SlotResponse create(SlotRequest r, Authentication auth) {
        UserAccount provider = current.require(auth);
        if (provider.getRole() != Role.PROVIDER)
            throw new ForbiddenException("Only providers can create availability");
        provider =
                users.findByIdForUpdate(provider.getId())
                        .orElseThrow(() -> new NotFoundException("Provider not found"));
        BusinessService service =
                services.findById(r.serviceId())
                        .orElseThrow(() -> new NotFoundException("Service not found"));
        if (!service.getProvider().getId().equals(provider.getId()))
            throw new ForbiddenException("You do not own this service");
        if (!service.isActive())
            throw new ConflictException("Cannot create slots for an inactive service");
        Instant end = r.startAt().plus(Duration.ofMinutes(service.getDurationMinutes()));
        if (slots.hasOverlap(provider.getId(), r.startAt(), end))
            throw new ConflictException("This time overlaps another availability slot");
        return SlotResponse.from(
                slots.save(new AvailabilitySlot(provider, service, r.startAt(), end)));
    }

    @Transactional
    public void delete(Long id, Authentication auth) {
        AvailabilitySlot s =
                slots.findByIdForUpdate(id)
                        .orElseThrow(() -> new NotFoundException("Slot not found"));
        UserAccount u = current.require(auth);
        if (!s.getProvider().getId().equals(u.getId()))
            throw new ForbiddenException("You do not own this slot");
        if (s.isBooked()) throw new ConflictException("A booked slot cannot be deleted");
        slots.delete(s);
    }

    @Transactional(readOnly = true)
    public Page<SlotResponse> available(
            Long serviceId, Long providerId, LocalDate date, Pageable pageable) {
        ZoneId utc = ZoneOffset.UTC;
        Instant from = (date == null ? Instant.now() : date.atStartOfDay(utc).toInstant());
        Instant to =
                (date == null
                        ? from.plus(90, java.time.temporal.ChronoUnit.DAYS)
                        : date.plusDays(1).atStartOfDay(utc).toInstant());
        return slots.findAvailable(serviceId, providerId, from, to, pageable)
                .map(SlotResponse::from);
    }
}
