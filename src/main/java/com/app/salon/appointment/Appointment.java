package com.app.salon.appointment;

import com.app.salon.service.BusinessService;
import com.app.salon.slot.AvailabilitySlot;
import com.app.salon.user.UserAccount;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(
        name = "appointments",
        indexes = {
            @Index(name = "idx_appointment_customer", columnList = "customer_id,status"),
            @Index(
                    name = "idx_appointment_provider_time",
                    columnList = "provider_id,start_at,end_at,status")
        })
public class Appointment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private UserAccount customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "provider_id", nullable = false)
    private UserAccount provider;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "service_id", nullable = false)
    private BusinessService service;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private AvailabilitySlot slot;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AppointmentStatus status = AppointmentStatus.BOOKED;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant rescheduledAt;
    private Instant cancelledAt;
    private Instant reminderQueuedAt;

    protected Appointment() {}

    public Appointment(UserAccount customer, AvailabilitySlot slot, String notes) {
        this.customer = customer;
        this.provider = slot.getProvider();
        this.service = slot.getService();
        this.slot = slot;
        this.startAt = slot.getStartAt();
        this.endAt = slot.getEndAt();
        this.price = slot.getService().getPrice();
        this.notes = notes;
    }

    public Long getId() {
        return id;
    }

    public UserAccount getCustomer() {
        return customer;
    }

    public UserAccount getProvider() {
        return provider;
    }

    public BusinessService getService() {
        return service;
    }

    public AvailabilitySlot getSlot() {
        return slot;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public String getNotes() {
        return notes;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getRescheduledAt() {
        return rescheduledAt;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public Instant getReminderQueuedAt() {
        return reminderQueuedAt;
    }

    public void reschedule(AvailabilitySlot newSlot) {
        slot = newSlot;
        startAt = newSlot.getStartAt();
        endAt = newSlot.getEndAt();
        rescheduledAt = Instant.now();
        reminderQueuedAt = null;
    }

    public void cancel() {
        status = AppointmentStatus.CANCELLED;
        cancelledAt = Instant.now();
    }

    public void markReminderQueued() {
        reminderQueuedAt = Instant.now();
    }
}
