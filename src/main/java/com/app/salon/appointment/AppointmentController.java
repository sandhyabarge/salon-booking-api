package com.app.salon.appointment;

import jakarta.validation.Valid;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import static com.app.salon.appointment.AppointmentDtos.*;

@RestController @RequestMapping("/api/appointments")
public class AppointmentController {
    private final AppointmentService service;public AppointmentController(AppointmentService service){this.service=service;}
    @PostMapping public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody BookingRequest r,Authentication a){return ResponseEntity.status(HttpStatus.CREATED).body(service.book(r,a));}
    @GetMapping public Page<AppointmentResponse> list(@RequestParam(required=false)AppointmentStatus status,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)Instant from,@RequestParam(required=false)@DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME)Instant to,@PageableDefault(size=20,sort="startAt",direction=Sort.Direction.ASC)Pageable pageable,Authentication a){return service.list(status,from,to,a,pageable);}
    @GetMapping("/{id}") public AppointmentResponse get(@PathVariable Long id,Authentication a){return service.get(id,a);}
    @DeleteMapping("/{id}") public AppointmentResponse cancel(@PathVariable Long id,Authentication a){return service.cancel(id,a);}
}
