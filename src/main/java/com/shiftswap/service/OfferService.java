package com.shiftswap.service;

import com.shiftswap.dto.OfferResponse;
import com.shiftswap.entity.OfferStatus;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.ShiftOffer;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.repository.ShiftOfferRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Service
public class OfferService {

    private final ShiftOfferRepository shiftOfferRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;
    private final int weeklyHoursLimit;

    public OfferService(ShiftOfferRepository shiftOfferRepository, ShiftRepository shiftRepository,
                        UserRepository userRepository, @Value("${app.weekly-hours-limit}") int weeklyHoursLimit) {
        this.shiftOfferRepository = shiftOfferRepository;
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
        this.weeklyHoursLimit = weeklyHoursLimit;
    }

    @Transactional
    public OfferResponse createOffer(Long shiftId, String email) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new NotFoundException("Shift not found"));
        if (!shift.getEmployee().getEmail().equals(email)) {
            throw new BusinessException("You can only offer your own shift");
        }
        if (shiftOfferRepository.existsByShiftIdAndStatus(shiftId, OfferStatus.OPEN)) {
            throw new BusinessException("Shift already has an open offer");
        }

        ShiftOffer offer = shiftOfferRepository.save(ShiftOffer.open(shift, LocalDateTime.now()));
        return toResponse(offer);
    }

    @Transactional(readOnly = true)
    public Page<OfferResponse> getOpenOffers(Pageable pageable) {
        return shiftOfferRepository.findByStatus(OfferStatus.OPEN, pageable).map(this::toResponse);
    }

    @CacheEvict(value = "shifts", allEntries = true)
    @Transactional
    public OfferResponse takeOffer(Long offerId, String email) {
        ShiftOffer offer = shiftOfferRepository.findById(offerId)
                .orElseThrow(() -> new NotFoundException("Offer not found"));
        User taker = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
        LocalDateTime now = LocalDateTime.now();
        offer.requireTakeableBy(taker, now);

        Shift shift = offer.getShift();
        long minutes = hoursInWeekInMinutes(email, shift.getStartsAt()) + durationInMinutes(shift);
        if (minutes > weeklyHoursLimit * 60L) {
            throw new BusinessException("Weekly hours limit of " + weeklyHoursLimit + " h would be exceeded");
        }

        offer.takeBy(taker, now);
        return toResponse(offer);
    }

    private long hoursInWeekInMinutes(String email, LocalDateTime dayInWeek) {
        LocalDate monday = dayInWeek.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDateTime weekStart = monday.atStartOfDay();
        LocalDateTime weekEnd = monday.plusDays(6).atTime(LocalTime.MAX);

        List<Shift> shifts = shiftRepository.findByEmployeeEmailAndStartsAtBetween(email, weekStart, weekEnd);
        long minutes = 0;
        for (Shift shift : shifts) {
            minutes += durationInMinutes(shift);
        }
        return minutes;
    }

    private long durationInMinutes(Shift shift) {
        return Duration.between(shift.getStartsAt(), shift.getEndsAt()).toMinutes();
    }

    private OfferResponse toResponse(ShiftOffer offer) {
        return new OfferResponse(
                offer.getId(),
                offer.getShift().getId(),
                offer.getShift().getStartsAt(),
                offer.getShift().getEndsAt(),
                offer.getOfferedBy().getName(),
                offer.getStatus(),
                offer.getCreatedAt());
    }
}
