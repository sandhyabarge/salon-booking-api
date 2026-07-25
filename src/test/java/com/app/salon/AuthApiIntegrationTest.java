package com.app.salon;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.app.salon.appointment.AppointmentRepository;
import com.app.salon.notification.NotificationRepository;
import com.app.salon.service.BusinessServiceRepository;
import com.app.salon.slot.AvailabilitySlotRepository;
import com.app.salon.user.UserRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired NotificationRepository notifications;
    @Autowired AppointmentRepository appointments;
    @Autowired AvailabilitySlotRepository slots;
    @Autowired BusinessServiceRepository services;

    @BeforeEach
    void clean() {
        notifications.deleteAll();
        appointments.deleteAll();
        slots.deleteAll();
        services.deleteAll();
        users.deleteAll();
    }

    @Test
    void registerReturnsTokenAndRejectsDuplicateEmail() throws Exception {
        String body =
                """
                {"email":"customer@example.com","password":"password123","displayName":"Alex","role":"CUSTOMER"}""";
        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("CUSTOMER"));
        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(body))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void validationErrorsUseProblemDetails() throws Exception {
        mvc.perform(
                        post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
{"email":"bad","password":"x","displayName":"","role":"CUSTOMER"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
    }
}
