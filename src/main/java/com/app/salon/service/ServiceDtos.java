package com.app.salon.service;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public final class ServiceDtos {
    private ServiceDtos() {}

    public record ServiceRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 1000) String description,
            @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal price,
            @Min(5) @Max(1440) int durationMinutes,
            Boolean active) {}

    public record ServiceResponse(
            Long id,
            Long providerId,
            String providerName,
            String name,
            String description,
            BigDecimal price,
            int durationMinutes,
            boolean active) {
        public static ServiceResponse from(BusinessService s) {
            return new ServiceResponse(
                    s.getId(),
                    s.getProvider().getId(),
                    s.getProvider().getDisplayName(),
                    s.getName(),
                    s.getDescription(),
                    s.getPrice(),
                    s.getDurationMinutes(),
                    s.isActive());
        }
    }
}
