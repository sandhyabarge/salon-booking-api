package com.app.salon;

import com.app.salon.appointment.AppointmentRepository;
import com.app.salon.appointment.AppointmentService;
import com.app.salon.appointment.AppointmentStatus;
import com.app.salon.service.BusinessService;
import com.app.salon.service.BusinessServiceRepository;
import com.app.salon.slot.AvailabilitySlot;
import com.app.salon.slot.AvailabilitySlotRepository;
import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import com.app.salon.appointment.*;
import com.app.salon.common.ConflictException;
import com.app.salon.service.*;
import com.app.salon.slot.*;
import com.app.salon.user.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import static com.app.salon.appointment.AppointmentDtos.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest
class BookingIntegrationTest {
    @Autowired
    AppointmentService booking;@Autowired
    AppointmentRepository appointments;@Autowired
    AvailabilitySlotRepository slots;@Autowired
    BusinessServiceRepository services;@Autowired
    UserRepository users;@Autowired PasswordEncoder encoder;
    UserAccount firstCustomer;UserAccount secondCustomer;
    AvailabilitySlot slot;AvailabilitySlot secondSlot;
    @BeforeEach void setUp(){
        appointments.deleteAll();slots.deleteAll();services.deleteAll();users.deleteAll();
        UserAccount provider=users.save(new UserAccount("provider@example.com",encoder.encode("password123"),"Morgan", Role.PROVIDER));
        firstCustomer=users.save(new UserAccount("first@example.com",encoder.encode("password123"),"First",Role.CUSTOMER));
        secondCustomer=users.save(new UserAccount("second@example.com",encoder.encode("password123"),"Second",Role.CUSTOMER));
        BusinessService haircut=services.save(new BusinessService(provider,"Haircut","Wash and cut",new BigDecimal("35.00"),45));
        Instant start=Instant.now().plusSeconds(86400);slot=slots.save(new AvailabilitySlot(provider,haircut,start,start.plusSeconds(2700)));
        Instant secondStart=start.plusSeconds(7200);secondSlot=slots.save(new AvailabilitySlot(provider,haircut,secondStart,secondStart.plusSeconds(2700)));
    }
    @Test void preventsDoubleBookingAndAllowsRebookingAfterCancellation(){
        AppointmentResponse first=booking.book(new BookingRequest(slot.getId(),"Window seat"),auth(firstCustomer));
        assertThatThrownBy(()->booking.book(new BookingRequest(slot.getId(),null),auth(secondCustomer))).isInstanceOf(ConflictException.class).hasMessageContaining("already been booked");
        booking.cancel(first.id(),auth(firstCustomer));
        AppointmentResponse replacement=booking.book(new BookingRequest(slot.getId(),null),auth(secondCustomer));
        assertThat(replacement.customerId()).isEqualTo(secondCustomer.getId());assertThat(replacement.status()).isEqualTo(AppointmentStatus.BOOKED);
    }
    @Test void reschedulesAtomicallyAndReleasesTheOriginalSlot(){
        AppointmentResponse original=booking.book(new BookingRequest(slot.getId(),"Window seat"),auth(firstCustomer));

        AppointmentResponse moved=booking.reschedule(original.id(),new RescheduleRequest(secondSlot.getId()),auth(firstCustomer));

        assertThat(moved.slotId()).isEqualTo(secondSlot.getId());
        assertThat(moved.startAt()).isCloseTo(secondSlot.getStartAt(),within(1, ChronoUnit.MICROS));
        assertThat(moved.rescheduledAt()).isNotNull();
        assertThat(slots.findById(slot.getId()).orElseThrow().isBooked()).isFalse();
        assertThat(slots.findById(secondSlot.getId()).orElseThrow().isBooked()).isTrue();
        AppointmentResponse replacement=booking.book(new BookingRequest(slot.getId(),null),auth(secondCustomer));
        assertThat(replacement.customerId()).isEqualTo(secondCustomer.getId());
    }
    @Test void cancelledAppointmentsCannotBeRescheduled(){
        AppointmentResponse original=booking.book(new BookingRequest(slot.getId(),null),auth(firstCustomer));
        booking.cancel(original.id(),auth(firstCustomer));

        assertThatThrownBy(()->booking.reschedule(original.id(),new RescheduleRequest(secondSlot.getId()),auth(firstCustomer)))
                .isInstanceOf(ConflictException.class).hasMessageContaining("cancelled appointment");
    }
    private Authentication auth(UserAccount u){return new UsernamePasswordAuthenticationToken(u.getEmail(),null);}
}
