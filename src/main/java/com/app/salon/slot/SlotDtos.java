package com.app.salon.slot;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class SlotDtos {
    private SlotDtos() {}

    public record SlotRequest(@NotNull Long serviceId, @NotNull @Future Instant startAt) {}

    public record SlotResponse(
            Long id,
            Long serviceId,
            String serviceName,
            Long providerId,
            String providerName,
            Instant startAt,
            Instant endAt,
            boolean available) {
        public static SlotResponse from(AvailabilitySlot s) {
            return new SlotResponse(
                    s.getId(),
                    s.getService().getId(),
                    s.getService().getName(),
                    s.getProvider().getId(),
                    s.getProvider().getDisplayName(),
                    s.getStartAt(),
                    s.getEndAt(),
                    !s.isBooked());
        }
    }
}
