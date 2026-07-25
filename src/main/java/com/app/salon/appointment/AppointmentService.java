package com.app.salon.appointment;

import static com.app.salon.appointment.AppointmentDtos.*;

import com.app.salon.common.*;
import com.app.salon.common.ConflictException;
import com.app.salon.common.CurrentUser;
import com.app.salon.common.ForbiddenException;
import com.app.salon.common.NotFoundException;
import com.app.salon.notification.*;
import com.app.salon.slot.*;
import com.app.salon.slot.AvailabilitySlot;
import com.app.salon.slot.AvailabilitySlotRepository;
import com.app.salon.user.*;
import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import java.time.Instant;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {
    private final AppointmentRepository appointments;
    private final AvailabilitySlotRepository slots;
    private final UserRepository users;
    private final CurrentUser current;
    private final NotificationService notifications;

    public AppointmentService(
            AppointmentRepository appointments,
            AvailabilitySlotRepository slots,
            UserRepository users,
            CurrentUser current,
            NotificationService notifications) {
        this.appointments = appointments;
        this.slots = slots;
        this.users = users;
        this.current = current;
        this.notifications = notifications;
    }

    @Transactional
    public AppointmentResponse book(BookingRequest r, Authentication auth) {
        UserAccount customer = current.require(auth);
        if (customer.getRole() != Role.CUSTOMER)
            throw new ForbiddenException("Only customers can book appointments");
        AvailabilitySlot slot =
                slots.findByIdForUpdate(r.slotId())
                        .orElseThrow(() -> new NotFoundException("Availability slot not found"));
        users.findByIdForUpdate(slot.getProvider().getId())
                .orElseThrow(() -> new NotFoundException("Provider not found"));
        if (slot.isBooked()) throw new ConflictException("This time slot has already been booked");
        if (!slot.getStartAt().isAfter(Instant.now()))
            throw new ConflictException("Past time slots cannot be booked");
        if (!slot.getService().isActive())
            throw new ConflictException("This service is no longer active");
        if (appointments.hasActiveOverlap(
                slot.getProvider().getId(), slot.getStartAt(), slot.getEndAt()))
            throw new ConflictException("The provider is already booked during this time");
        slot.book();
        Appointment a =
                appointments.save(
                        new Appointment(
                                customer, slot, r.notes() == null ? null : r.notes().trim()));
        notifications.queueLifecycle(a, NotificationType.BOOKING_CONFIRMATION);
        return AppointmentResponse.from(a);
    }

    @Transactional
    public AppointmentResponse cancel(Long id, Authentication auth) {
        Appointment a =
                appointments
                        .findByIdForUpdate(id)
                        .orElseThrow(() -> new NotFoundException("Appointment not found"));
        UserAccount actor = current.require(auth);
        boolean allowed =
                a.getCustomer().getId().equals(actor.getId())
                        || a.getProvider().getId().equals(actor.getId());
        if (!allowed) throw new ForbiddenException("You cannot cancel this appointment");
        if (a.getStatus() == AppointmentStatus.CANCELLED)
            throw new ConflictException("Appointment is already cancelled");
        AvailabilitySlot slot =
                slots.findByIdForUpdate(a.getSlot().getId())
                        .orElseThrow(() -> new NotFoundException("Availability slot not found"));
        a.cancel();
        slot.release();
        notifications.skipPending(a.getId(), false, "Appointment was cancelled");
        notifications.queueLifecycle(a, NotificationType.CANCELLATION);
        return AppointmentResponse.from(a);
    }

    @Transactional
    public AppointmentResponse reschedule(Long id, RescheduleRequest r, Authentication auth) {
        Appointment appointment =
                appointments
                        .findByIdForUpdate(id)
                        .orElseThrow(() -> new NotFoundException("Appointment not found"));
        UserAccount actor = current.require(auth);
        checkVisible(appointment, actor);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED)
            throw new ConflictException("A cancelled appointment cannot be rescheduled");
        if (appointment.getSlot().getId().equals(r.newSlotId()))
            throw new ConflictException("Appointment is already scheduled in this slot");

        AvailabilitySlot newSlot =
                slots.findByIdForUpdate(r.newSlotId())
                        .orElseThrow(
                                () -> new NotFoundException("New availability slot not found"));
        users.findByIdForUpdate(newSlot.getProvider().getId())
                .orElseThrow(() -> new NotFoundException("Provider not found"));
        if (newSlot.isBooked())
            throw new ConflictException("The requested time slot has already been booked");
        if (!newSlot.getStartAt().isAfter(Instant.now()))
            throw new ConflictException("Past time slots cannot be selected");
        if (!newSlot.getService().isActive())
            throw new ConflictException("This service is no longer active");
        if (!newSlot.getProvider().getId().equals(appointment.getProvider().getId())
                || !newSlot.getService().getId().equals(appointment.getService().getId()))
            throw new ConflictException(
                    "Rescheduling requires a slot for the same provider and service");
        if (appointments.hasActiveOverlapExcluding(
                newSlot.getProvider().getId(),
                appointment.getId(),
                newSlot.getStartAt(),
                newSlot.getEndAt()))
            throw new ConflictException("The provider is already booked during this time");

        AvailabilitySlot oldSlot =
                slots.findByIdForUpdate(appointment.getSlot().getId())
                        .orElseThrow(
                                () -> new NotFoundException("Current availability slot not found"));
        oldSlot.release();
        newSlot.book();
        appointment.reschedule(newSlot);
        notifications.skipPending(appointment.getId(), true, "Appointment was rescheduled");
        notifications.queueLifecycle(appointment, NotificationType.RESCHEDULED);
        return AppointmentResponse.from(appointment);
    }

    @Transactional(readOnly = true)
    public AppointmentResponse get(Long id, Authentication auth) {
        Appointment a =
                appointments
                        .findById(id)
                        .orElseThrow(() -> new NotFoundException("Appointment not found"));
        checkVisible(a, current.require(auth));
        return AppointmentResponse.from(a);
    }

    @Transactional(readOnly = true)
    public Page<AppointmentResponse> list(
            AppointmentStatus status,
            Instant from,
            Instant to,
            Authentication auth,
            Pageable pageable) {
        UserAccount u = current.require(auth);
        Specification<Appointment> spec =
                u.getRole() == Role.CUSTOMER
                        ? (root, q, cb) -> cb.equal(root.get("customer").get("id"), u.getId())
                        : (root, q, cb) -> cb.equal(root.get("provider").get("id"), u.getId());
        if (status != null) spec = spec.and((root, q, cb) -> cb.equal(root.get("status"), status));
        if (from != null)
            spec = spec.and((root, q, cb) -> cb.greaterThanOrEqualTo(root.get("startAt"), from));
        if (to != null) spec = spec.and((root, q, cb) -> cb.lessThan(root.get("startAt"), to));
        return appointments.findAll(spec, pageable).map(AppointmentResponse::from);
    }

    private void checkVisible(Appointment a, UserAccount u) {
        if (!a.getCustomer().getId().equals(u.getId())
                && !a.getProvider().getId().equals(u.getId()))
            throw new ForbiddenException("You cannot view this appointment");
    }
}
