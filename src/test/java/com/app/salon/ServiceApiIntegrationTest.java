package com.app.salon;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.app.salon.appointment.AppointmentRepository;
import com.app.salon.auth.JwtService;
import com.app.salon.notification.NotificationRepository;
import com.app.salon.service.BusinessService;
import com.app.salon.service.BusinessServiceRepository;
import com.app.salon.slot.AvailabilitySlotRepository;
import com.app.salon.user.Role;
import com.app.salon.user.UserAccount;
import com.app.salon.user.UserRepository;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServiceApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired BusinessServiceRepository services;
    @Autowired AvailabilitySlotRepository slots;
    @Autowired AppointmentRepository appointments;
    @Autowired NotificationRepository notifications;
    @Autowired PasswordEncoder passwordEncoder;
    @Autowired JwtService jwt;

    UserAccount provider;
    UserAccount otherProvider;
    UserAccount customer;

    @BeforeEach
    void setUp() {
        notifications.deleteAll();
        appointments.deleteAll();
        slots.deleteAll();
        services.deleteAll();
        users.deleteAll();

        provider =
                users.save(
                        new UserAccount(
                                "provider@example.com",
                                passwordEncoder.encode("password123"),
                                "Morgan",
                                Role.PROVIDER));
        otherProvider =
                users.save(
                        new UserAccount(
                                "other-provider@example.com",
                                passwordEncoder.encode("password123"),
                                "Taylor",
                                Role.PROVIDER));
        customer =
                users.save(
                        new UserAccount(
                                "customer@example.com",
                                passwordEncoder.encode("password123"),
                                "Alex",
                                Role.CUSTOMER));
    }

    @Test
    void publicCanSearchAndReadServices() throws Exception {
        BusinessService haircut = saveService(provider, "Haircut", "Wash and cut", "35.00");
        BusinessService hidden = saveService(provider, "Colour", "Full colour", "80.00");
        hidden.update(
                hidden.getName(),
                hidden.getDescription(),
                hidden.getPrice(),
                hidden.getDurationMinutes(),
                false);
        services.save(hidden);

        mvc.perform(get("/api/services").param("q", "hair").param("sort", "price,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(haircut.getId()))
                .andExpect(jsonPath("$.content[0].name").value("Haircut"))
                .andExpect(jsonPath("$.content[0].active").value(true));

        mvc.perform(get("/api/services/{id}", haircut.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.providerId").value(provider.getId()))
                .andExpect(jsonPath("$.price").value(35.00));
    }

    @Test
    void providerCanCreateUpdateAndSoftDeleteOwnedService() throws Exception {
        String token = jwt.create(provider);

        String response =
                mvc.perform(
                                post("/api/services")
                                        .header("Authorization", bearer(token))
                                        .contentType(MediaType.APPLICATION_JSON)
                                        .content(
                                                """
                                                {
                                                  "name": " Haircut ",
                                                  "description": " Wash and cut ",
                                                  "price": 35.00,
                                                  "durationMinutes": 45
                                                }
                                                """))
                        .andExpect(status().isCreated())
                        .andExpect(jsonPath("$.name").value("Haircut"))
                        .andExpect(jsonPath("$.description").value("Wash and cut"))
                        .andExpect(jsonPath("$.providerId").value(provider.getId()))
                        .andReturn()
                        .getResponse()
                        .getContentAsString();

        Long id =
                new com.fasterxml.jackson.databind.ObjectMapper()
                        .readTree(response)
                        .path("id")
                        .longValue();

        mvc.perform(
                        put("/api/services/{id}", id)
                                .header("Authorization", bearer(token))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "name": "Premium Haircut",
                                          "description": "Wash, cut, and style",
                                          "price": 50.00,
                                          "durationMinutes": 60,
                                          "active": true
                                        }
                                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Premium Haircut"))
                .andExpect(jsonPath("$.price").value(50.00))
                .andExpect(jsonPath("$.durationMinutes").value(60));

        mvc.perform(delete("/api/services/{id}", id).header("Authorization", bearer(token)))
                .andExpect(status().isNoContent());

        org.assertj.core.api.Assertions.assertThat(services.findById(id).orElseThrow().isActive())
                .isFalse();
        mvc.perform(get("/api/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void customerAndAnonymousUserCannotManageServices() throws Exception {
        String validRequest =
                """
                {
                  "name": "Haircut",
                  "description": "Wash and cut",
                  "price": 35.00,
                  "durationMinutes": 45
                }
                """;

        mvc.perform(
                        post("/api/services")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequest))
                .andExpect(status().isUnauthorized());

        mvc.perform(
                        post("/api/services")
                                .header("Authorization", bearer(jwt.create(customer)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(validRequest))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("Only providers can manage services"));
    }

    @Test
    void providerCannotModifyAnotherProvidersService() throws Exception {
        BusinessService service = saveService(provider, "Haircut", "Wash and cut", "35.00");
        String otherProviderToken = jwt.create(otherProvider);

        mvc.perform(
                        put("/api/services/{id}", service.getId())
                                .header("Authorization", bearer(otherProviderToken))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "name": "Changed",
                                          "description": "Not allowed",
                                          "price": 1.00,
                                          "durationMinutes": 30
                                        }
                                        """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("You do not own this service"));

        mvc.perform(
                        delete("/api/services/{id}", service.getId())
                                .header("Authorization", bearer(otherProviderToken)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidServicePayloadAndPriceRangeReturnProblemDetails() throws Exception {
        mvc.perform(
                        post("/api/services")
                                .header("Authorization", bearer(jwt.create(provider)))
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        """
                                        {
                                          "name": "",
                                          "description": "",
                                          "price": -1.00,
                                          "durationMinutes": 1
                                        }
                                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.durationMinutes").exists());

        mvc.perform(get("/api/services").param("minPrice", "100.00").param("maxPrice", "10.00"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("minPrice must not exceed maxPrice"));
    }

    private BusinessService saveService(
            UserAccount owner, String name, String description, String price) {
        return services.save(
                new BusinessService(owner, name, description, new BigDecimal(price), 45));
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
