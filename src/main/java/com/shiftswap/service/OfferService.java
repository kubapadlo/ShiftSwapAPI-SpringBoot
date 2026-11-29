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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
public class OfferService {

    private final ShiftOfferRepository shiftOfferRepository;
    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;

    public OfferService(ShiftOfferRepository shiftOfferRepository, ShiftRepository shiftRepository,
                        UserRepository userRepository) {
        this.shiftOfferRepository = shiftOfferRepository;
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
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
        offer.takeBy(taker, LocalDateTime.now());
        return toResponse(offer);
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
