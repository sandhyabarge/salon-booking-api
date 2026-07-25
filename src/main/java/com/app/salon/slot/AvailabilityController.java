package com.app.salon.slot;

import static com.app.salon.slot.SlotDtos.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/slots")
public class AvailabilityController {
    private final AvailabilityService availability;

    public AvailabilityController(AvailabilityService availability) {
        this.availability = availability;
    }

    @GetMapping
    @Operation(
            summary = "View available slots",
            description =
                    "Filter available slots and optionally sort using startAt, endAt, or id. Leave sort empty to use startAt ascending.")
    public Page<SlotResponse> list(
            @RequestParam(required = false) Long serviceId,
            @RequestParam(required = false) Long providerId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
                    LocalDate date,
            @ParameterObject @PageableDefault(size = 20, sort = "startAt") Pageable pageable) {
        return availability.available(serviceId, providerId, date, pageable);
    }

    @PostMapping
    public ResponseEntity<SlotResponse> create(
            @Valid @RequestBody SlotRequest r, Authentication a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(availability.create(r, a));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication a) {
        availability.delete(id, a);
    }
}
