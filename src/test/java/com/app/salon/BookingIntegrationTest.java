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
    AvailabilitySlot slot;
    @BeforeEach void setUp(){
        appointments.deleteAll();slots.deleteAll();services.deleteAll();users.deleteAll();
        UserAccount provider=users.save(new UserAccount("provider@example.com",encoder.encode("password123"),"Morgan", Role.PROVIDER));
        firstCustomer=users.save(new UserAccount("first@example.com",encoder.encode("password123"),"First",Role.CUSTOMER));
        secondCustomer=users.save(new UserAccount("second@example.com",encoder.encode("password123"),"Second",Role.CUSTOMER));
        BusinessService haircut=services.save(new BusinessService(provider,"Haircut","Wash and cut",new BigDecimal("35.00"),45));
        Instant start=Instant.now().plusSeconds(86400);slot=slots.save(new AvailabilitySlot(provider,haircut,start,start.plusSeconds(2700)));
    }
    @Test void preventsDoubleBookingAndAllowsRebookingAfterCancellation(){
        AppointmentResponse first=booking.book(new BookingRequest(slot.getId(),"Window seat"),auth(firstCustomer));
        assertThatThrownBy(()->booking.book(new BookingRequest(slot.getId(),null),auth(secondCustomer))).isInstanceOf(ConflictException.class).hasMessageContaining("already been booked");
        booking.cancel(first.id(),auth(firstCustomer));
        AppointmentResponse replacement=booking.book(new BookingRequest(slot.getId(),null),auth(secondCustomer));
        assertThat(replacement.customerId()).isEqualTo(secondCustomer.getId());assertThat(replacement.status()).isEqualTo(AppointmentStatus.BOOKED);
    }
    private Authentication auth(UserAccount u){return new UsernamePasswordAuthenticationToken(u.getEmail(),null);}
}
