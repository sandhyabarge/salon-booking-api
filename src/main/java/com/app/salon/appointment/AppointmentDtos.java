package com.app.salon.appointment;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.Instant;
public final class AppointmentDtos {
    private AppointmentDtos(){}
    public record BookingRequest(@NotNull Long slotId,@Size(max=500)String notes){}
    public record AppointmentResponse(Long id,Long customerId,String customerName,Long providerId,String providerName,Long serviceId,String serviceName,Long slotId,Instant startAt,Instant endAt,BigDecimal price,String notes,AppointmentStatus status,Instant createdAt,Instant cancelledAt){
        public static AppointmentResponse from(Appointment a){return new AppointmentResponse(a.getId(),a.getCustomer().getId(),a.getCustomer().getDisplayName(),a.getProvider().getId(),a.getProvider().getDisplayName(),a.getService().getId(),a.getService().getName(),a.getSlot().getId(),a.getStartAt(),a.getEndAt(),a.getPrice(),a.getNotes(),a.getStatus(),a.getCreatedAt(),a.getCancelledAt());}
    }
}
