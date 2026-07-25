package com.app.salon.appointment;

import static com.app.salon.appointment.AppointmentDtos.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.Instant;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Appointments", description = "Book, view, cancel, and reschedule appointments")
public class AppointmentController {
    private final AppointmentService service;

    public AppointmentController(AppointmentService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<AppointmentResponse> book(
            @Valid @RequestBody BookingRequest r, Authentication a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.book(r, a));
    }

    @GetMapping
    @Operation(
            summary = "View my appointments",
            description =
                    "Customers see their own appointments; providers see appointments assigned to them. Leave sort empty to use startAt ascending, or use a valid value such as startAt,asc.")
    public Page<AppointmentResponse> list(
            @RequestParam(required = false) AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    Instant to,
            @ParameterObject
                    @PageableDefault(size = 20, sort = "startAt", direction = Sort.Direction.ASC)
                    Pageable pageable,
            Authentication a) {
        return service.list(status, from, to, a, pageable);
    }

    @GetMapping("/{id}")
    public AppointmentResponse get(@PathVariable Long id, Authentication a) {
        return service.get(id, a);
    }

    @PatchMapping("/{id}/reschedule")
    @Operation(
            summary = "Reschedule an appointment",
            description =
                    "Moves an active appointment to an available future slot for the same provider and service. The old slot is released and the new slot is reserved atomically.")
    @ApiResponses({
        @ApiResponse(
                responseCode = "200",
                description = "Appointment rescheduled",
                content = @Content(schema = @Schema(implementation = AppointmentResponse.class))),
        @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content),
        @ApiResponse(
                responseCode = "403",
                description = "User is not an appointment participant",
                content = @Content),
        @ApiResponse(
                responseCode = "404",
                description = "Appointment or slot not found",
                content = @Content),
        @ApiResponse(
                responseCode = "409",
                description =
                        "Appointment is cancelled, or target slot is unavailable or incompatible",
                content = @Content)
    })
    public AppointmentResponse reschedule(
            @PathVariable @Schema(description = "Appointment ID", example = "1") Long id,
            @Valid @RequestBody RescheduleRequest r,
            Authentication a) {
        return service.reschedule(id, r, a);
    }

    @DeleteMapping("/{id}")
    public AppointmentResponse cancel(@PathVariable Long id, Authentication a) {
        return service.cancel(id, a);
    }
}
