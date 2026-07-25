package com.app.salon.slot;

import com.app.salon.service.BusinessService;
import com.app.salon.user.UserAccount;
import jakarta.persistence.*;
import java.time.*;

@Entity
@Table(
        name = "availability_slots",
        indexes = {
            @Index(name = "idx_slot_provider_time", columnList = "provider_id,start_at,end_at"),
            @Index(name = "idx_slot_service_time", columnList = "service_id,start_at")
        },
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_provider_slot",
                        columnNames = {"provider_id", "start_at", "end_at"}))
public class AvailabilitySlot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private UserAccount provider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private BusinessService service;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(nullable = false)
    private boolean booked = false;

    protected AvailabilitySlot() {}

    public AvailabilitySlot(
            UserAccount provider, BusinessService service, Instant startAt, Instant endAt) {
        this.provider = provider;
        this.service = service;
        this.startAt = startAt;
        this.endAt = endAt;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getProvider() {
        return provider;
    }

    public BusinessService getService() {
        return service;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public boolean isBooked() {
        return booked;
    }

    public void book() {
        booked = true;
    }

    public void release() {
        booked = false;
    }
}
