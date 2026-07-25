package com.app.salon.service;

import static com.app.salon.service.ServiceDtos.*;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import java.math.BigDecimal;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.*;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/services")
public class BusinessServiceController {
    private final BusinessServiceManager manager;

    public BusinessServiceController(BusinessServiceManager manager) {
        this.manager = manager;
    }

    @GetMapping
    @Operation(
            summary = "Search services",
            description =
                    "Filter services and optionally sort using name, price, durationMinutes, createdAt, active, or id. Leave sort empty to use name ascending.")
    public Page<ServiceResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @RequestParam(required = false) Long providerId,
            @RequestParam(required = false) Boolean active,
            @ParameterObject @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return manager.search(q, minPrice, maxPrice, providerId, active, pageable);
    }

    @GetMapping("/{id}")
    public ServiceResponse get(@PathVariable Long id) {
        return manager.get(id);
    }

    @PostMapping
    public ResponseEntity<ServiceResponse> create(
            @Valid @RequestBody ServiceRequest r, Authentication a) {
        return ResponseEntity.status(HttpStatus.CREATED).body(manager.create(r, a));
    }

    @PutMapping("/{id}")
    public ServiceResponse update(
            @PathVariable Long id, @Valid @RequestBody ServiceRequest r, Authentication a) {
        return manager.update(id, r, a);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, Authentication a) {
        manager.delete(id, a);
    }
}
