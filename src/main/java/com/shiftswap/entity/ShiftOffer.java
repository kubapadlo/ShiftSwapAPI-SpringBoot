package com.shiftswap.entity;

import com.shiftswap.exception.BusinessException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.LocalDateTime;

@Entity
@Table(name = "shift_offers")
public class ShiftOffer {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shift_id", nullable = false)
    private Shift shift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "offered_by_id", nullable = false)
    private User offeredBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "taken_by_id")
    private User takenBy;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OfferStatus status;

    // ------optimistic-lock------
    @Version
    private Long version;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected ShiftOffer() {
    }

    private ShiftOffer(Shift shift, LocalDateTime createdAt) {
        this.shift = shift;
        this.offeredBy = shift.getEmployee();
        this.status = OfferStatus.OPEN;
        this.createdAt = createdAt;
    }

    public static ShiftOffer open(Shift shift, LocalDateTime now) {
        requireNotStarted(shift, now);
        return new ShiftOffer(shift, now);
    }

    public void requireTakeableBy(User taker, LocalDateTime now) {
        if (status != OfferStatus.OPEN) {
            throw new BusinessException("Offer is not open");
        }
        if (offeredBy.getEmail().equals(taker.getEmail())) {
            throw new BusinessException("You cannot take your own offer");
        }
        requireNotStarted(shift, now);
    }

    public void takeBy(User taker, LocalDateTime now) {
        requireTakeableBy(taker, now);
        shift.setEmployee(taker);
        status = OfferStatus.TAKEN;
        takenBy = taker;
    }

    private static void requireNotStarted(Shift shift, LocalDateTime now) {
        if (!shift.getStartsAt().isAfter(now)) {
            throw new BusinessException("Shift has already started");
        }
    }

    public Long getId() {
        return id;
    }

    public Shift getShift() {
        return shift;
    }

    public User getOfferedBy() {
        return offeredBy;
    }

    public User getTakenBy() {
        return takenBy;
    }

    public OfferStatus getStatus() {
        return status;
    }

    public Long getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
